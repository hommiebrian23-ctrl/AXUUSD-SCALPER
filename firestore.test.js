const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_trader_123";
const BOB_UID = "bob_trader_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function validTimestamp(offsetMs = -2000) {
  return new Date(Date.now() + offsetMs);
}

test("Unauthenticated user: cannot read or write any trading collection or vault", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = validTimestamp();

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("mt5_accounts").get());
  await assertFails(unauthDb.collection("mt5_credential_vault").doc(`${ALICE_UID}_acc1`).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      activeProvider: "DERIV",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Server-only credential vault: permanently denies all client reads and writes even for owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("mt5_credential_vault").doc(`${ALICE_UID}_acc1`).get());
  await assertFails(aliceDb.collection("mt5_credential_vault").get());
  await assertFails(
    aliceDb.collection("mt5_credential_vault").doc(`${ALICE_UID}_acc1`).set({
      userId: ALICE_UID,
      accountId: "acc1",
      ciphertext: "secret",
      iv: "iv",
      authTag: "tag",
      keyVersion: 1,
      updatedAt: validTimestamp(),
    })
  );
});

test("User profile: owner create & partial update succeed; cross-user, shadow fields, and future timestamps fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = validTimestamp(-10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Scalper",
      email: "alice@example.com",
      activeProvider: "DERIV",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activeProvider: "TICKERALL",
      activeMt5AccountId: "mt5_exness_01",
      mt5BackendUrl: "https://tickerall-backend.example.run.app",
      updatedAt: validTimestamp(-1000),
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      activeProvider: "DERIV",
      updatedAt: validTimestamp(-500),
    })
  );

  // Immutable createdAt mutation denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: validTimestamp(-500),
      updatedAt: validTimestamp(-500),
    })
  );

  // Shadow field injection denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: validTimestamp(-500),
    })
  );

  // Future timestamp tampering denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activeProvider: "DERIV",
      updatedAt: validTimestamp(+60000),
    })
  );
});

test("MT5 accounts subcollection: owner CRUD & list succeed; plaintext password field or cross-user access rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = validTimestamp(-8000);

  const accountRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("mt5_accounts")
    .doc("mt5_justmarkets_demo");

  // Exact Kotlin-mirrored create payload with official TickerAll accountId (no plaintext password)
  await assertSucceeds(
    accountRef.set({
      userId: ALICE_UID,
      tickerallAccountId: "acc_8Kd3Demo01",
      platform: "mt5",
      terminalType: "MOBILE",
      brokerName: "JustMarkets",
      accountNumberMasked: "••••4892",
      accountNumberLast4: "4892",
      server: "JustMarkets-Demo",
      environment: "DEMO",
      connectionStatus: "DISCONNECTED",
      testModePassed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Owner list query on subcollection succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("mt5_accounts").get()
  );

  // Owner partial update succeeds
  await assertSucceeds(
    accountRef.update({
      connectionStatus: "CONNECTED",
      testModePassed: true,
      updatedAt: validTimestamp(-1000),
    })
  );

  // Reject storing plaintext password or unexpected @DocumentId `id` field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("mt5_accounts").doc("mt5_bad_pw").set({
      userId: ALICE_UID,
      brokerName: "Exness",
      accountNumberMasked: "••••1111",
      accountNumberLast4: "1111",
      server: "Exness-MT5Trial",
      password: "plaintext_not_allowed",
      environment: "DEMO",
      connectionStatus: "DISCONNECTED",
      testModePassed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("mt5_accounts").doc("mt5_bad_id").set({
      id: "mt5_bad_id",
      userId: ALICE_UID,
      brokerName: "XM",
      accountNumberMasked: "••••2222",
      accountNumberLast4: "2222",
      server: "XMGlobal-MT5",
      environment: "DEMO",
      connectionStatus: "DISCONNECTED",
      testModePassed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user isolation
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("mt5_accounts").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("mt5_accounts").doc("mt5_justmarkets_demo").delete()
  );
});

test("Risk settings subcollection: valid bounds & Emergency Stop toggle succeed; invalid values fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = validTimestamp(-5000);
  const riskRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("risk_settings")
    .doc("mt5_justmarkets_demo");

  await assertSucceeds(
    riskRef.set({
      userId: ALICE_UID,
      provider: "TICKERALL",
      accountKey: "mt5_justmarkets_demo",
      maxDailyLoss: 50.0,
      dailyProfitTarget: 150.0,
      riskPercent: 1.5,
      maxOpenPositions: 3,
      defaultLotSize: 0.05,
      stopLossPoints: 250.0,
      takeProfitPoints: 500.0,
      trailingStopPoints: 100.0,
      emergencyStopActive: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    riskRef.update({
      emergencyStopActive: true,
      riskPercent: 2.0,
      maxOpenPositions: 1,
      updatedAt: validTimestamp(-500),
    })
  );

  // Invalid negative lot size rejected
  await assertFails(
    riskRef.update({
      defaultLotSize: 0,
      updatedAt: validTimestamp(-400),
    })
  );

  // Invalid riskPercent > 100 rejected
  await assertFails(
    riskRef.update({
      riskPercent: 150,
      updatedAt: validTimestamp(-350),
    })
  );

  // Changing immutable provider rejected
  await assertFails(
    riskRef.update({
      provider: "DERIV",
      updatedAt: validTimestamp(-300),
    })
  );
});

test("Verification runs subcollection: owner create & list succeed; post-create tampering rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = validTimestamp(-3000);
  const runRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("test_runs")
    .doc("run_2026_01");

  await assertSucceeds(
    runRef.set({
      userId: ALICE_UID,
      accountKey: "mt5_justmarkets_demo",
      derivLoginPassed: true,
      derivTradePassed: true,
      mt5DemoConnectPassed: true,
      mt5AccountInfoPassed: true,
      mt5PricePassed: true,
      mt5DemoOrderPassed: true,
      mt5PositionMonitorPassed: true,
      mt5ReconnectPassed: true,
      allPassed: true,
      summary: "All 8 verification steps passed against live Deriv and MT5 Demo bridge.",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("test_runs").get()
  );

  // Audit records cannot be mutated after write
  await assertFails(
    runRef.update({
      allPassed: false,
      updatedAt: validTimestamp(-100),
    })
  );
});
