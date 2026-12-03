/**
 * Pre-trade validator for MT5 orders.
 * Enforces symbol availability, broker lot bounds/step, stop-distance rules,
 * account-specific risk limits, Emergency Stop kill switch, and Live Test Mode gate.
 */
export function validateMt5Order({
  accountMeta,
  riskSettings,
  order,
  symbolSpec,
  liveTick,
  openPositionsCount = 0,
  dailyPnl = 0,
}) {
  const errors = [];

  if (!accountMeta) {
    return { valid: false, errors: ["MT5 account metadata not found."] };
  }

  // 1. Emergency Stop Trading kill switch
  if (riskSettings?.emergencyStopActive) {
    errors.push("Emergency Stop Trading is active for this account. Reset Emergency Stop before placing orders.");
  }

  // 2. Test Mode Gate: block real-money LIVE trading until demo/health verification passes
  if (accountMeta.environment === "LIVE" && !accountMeta.testModePassed) {
    errors.push(
      "Real-money MT5 trading is locked until all Test Mode verification checks pass on a Demo account."
    );
  }

  // 3. Risk limits: max open positions, max daily loss, daily profit target
  const maxPositions = Number(riskSettings?.maxOpenPositions ?? 3);
  if (openPositionsCount >= maxPositions) {
    errors.push(`Max open positions reached (${openPositionsCount}/${maxPositions}).`);
  }

  const maxDailyLoss = Number(riskSettings?.maxDailyLoss ?? 0);
  if (maxDailyLoss > 0 && dailyPnl <= -Math.abs(maxDailyLoss)) {
    errors.push(`Max daily loss limit reached (${dailyPnl.toFixed(2)} <= -${maxDailyLoss.toFixed(2)}).`);
  }

  const dailyProfitTarget = Number(riskSettings?.dailyProfitTarget ?? 0);
  if (dailyProfitTarget > 0 && dailyPnl >= dailyProfitTarget) {
    errors.push(`Daily profit target already reached (${dailyPnl.toFixed(2)} >= ${dailyProfitTarget.toFixed(2)}).`);
  }

  // 4. Symbol & side checks
  const side = String(order?.side || "").toUpperCase();
  if (side !== "BUY" && side !== "SELL") {
    errors.push("Order side must be BUY or SELL.");
  }

  if (!order?.symbol || typeof order.symbol !== "string") {
    errors.push("Symbol is required.");
  } else if (symbolSpec && symbolSpec.tradeAllowed === false) {
    errors.push(`Symbol ${order.symbol} is currently not tradable on this broker.`);
  }

  // 5. Volume validation against broker minLot / maxLot / lotStep
  const volume = Number(order?.volume);
  const minLot = Number(symbolSpec?.volumeMin ?? symbolSpec?.minLot ?? 0.01);
  const maxLot = Number(symbolSpec?.volumeMax ?? symbolSpec?.maxLot ?? 100);
  const lotStep = Number(symbolSpec?.volumeStep ?? symbolSpec?.lotStep ?? 0.01);

  if (!Number.isFinite(volume) || volume <= 0) {
    errors.push("Order volume must be a positive number.");
  } else {
    if (volume < minLot - 1e-9) {
      errors.push(`Volume ${volume} is below broker minimum lot (${minLot}).`);
    }
    if (volume > maxLot + 1e-9) {
      errors.push(`Volume ${volume} exceeds broker maximum lot (${maxLot}).`);
    }
    if (lotStep > 0) {
      const steps = (volume - minLot) / lotStep;
      const remainder = Math.abs(steps - Math.round(steps));
      if (remainder > 1e-4) {
        errors.push(`Volume ${volume} must align to broker lot step (${lotStep}).`);
      }
    }
  }

  // 6. Stop-distance validation (SL & TP against live bid/ask and broker stopsLevel)
  const bid = Number(liveTick?.bid ?? 0);
  const ask = Number(liveTick?.ask ?? 0);
  const point = Number(symbolSpec?.point ?? 0.01);
  const stopsLevel = Number(symbolSpec?.stopsLevel ?? symbolSpec?.trade_stops_level ?? 0);
  const minStopDistance = stopsLevel * point;

  const sl = order?.stopLoss ? Number(order.stopLoss) : 0;
  const tp = order?.takeProfit ? Number(order.takeProfit) : 0;

  if (sl > 0 && bid > 0 && ask > 0) {
    if (side === "BUY") {
      if (sl >= bid) errors.push("For BUY orders, Stop Loss must be below current Bid price.");
      else if (minStopDistance > 0 && bid - sl < minStopDistance) {
        errors.push(`Stop Loss is closer than broker minimum stop distance (${stopsLevel} pts).`);
      }
    } else if (side === "SELL") {
      if (sl <= ask) errors.push("For SELL orders, Stop Loss must be above current Ask price.");
      else if (minStopDistance > 0 && sl - ask < minStopDistance) {
        errors.push(`Stop Loss is closer than broker minimum stop distance (${stopsLevel} pts).`);
      }
    }
  }

  if (tp > 0 && bid > 0 && ask > 0) {
    if (side === "BUY") {
      if (tp <= ask) errors.push("For BUY orders, Take Profit must be above current Ask price.");
      else if (minStopDistance > 0 && tp - ask < minStopDistance) {
        errors.push(`Take Profit is closer than broker minimum stop distance (${stopsLevel} pts).`);
      }
    } else if (side === "SELL") {
      if (tp >= bid) errors.push("For SELL orders, Take Profit must be below current Bid price.");
      else if (minStopDistance > 0 && bid - tp < minStopDistance) {
        errors.push(`Take Profit is closer than broker minimum stop distance (${stopsLevel} pts).`);
      }
    }
  }

  return {
    valid: errors.length === 0,
    errors,
  };
}
