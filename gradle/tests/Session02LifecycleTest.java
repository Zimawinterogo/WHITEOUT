import dev.whiteout.power.*;

public final class Session02LifecycleTest {
 private static void check(boolean ok, String msg) {
  if (!ok) throw new AssertionError(msg);
 }

 public static void main(String[] args) {
  // 1. StoryPause contract: every Session 02 system must stay silent/no-op when paused=true
  var df = new DeadFrequencyPolicy.State();
  var tr = new TransformerNetworkPolicy.State();
  var disp = new DispatchOfficePolicy.State();
  var ws = new WeatherStationPolicy.State();
  var dir = new AudioHorrorDirectorPolicy.State();

  check(df.tryTrigger(1, true, true, 100).isEmpty(), "DeadFrequency must pause");
  check(tr.tryTriggerAnomaly(1, true, 100).isEmpty(), "Transformer must pause");
  check(disp.tryTrigger(1, true).isEmpty(), "DispatchOffice must pause");
  check(ws.tryTrigger(WeatherStationPolicy.defaultSpecs(), 1, true).isEmpty(), "WeatherStation must pause");
  check(dir.selectEvent(new AudioHorrorDirectorPolicy.Context(5, true, false, false, false, 1000, 0), 0.2).isEmpty(),
   "AudioHorrorDirector must pause");

  // 2. Full 10-cycle progression produces zero duplicate triggers
  long tick = 0;
  for (int c = 1; c <= 10; c++) {
   tick += 200;
   check(df.tryTrigger(c, true, false, tick).isPresent(), "DF cycle " + c + " should trigger once");
   check(df.tryTrigger(c, true, false, tick + 500).isEmpty(), "DF cycle " + c + " must not repeat");

   check(tr.tryTriggerAnomaly(c, false, tick).isPresent(), "TR cycle " + c + " should trigger once");
   check(tr.tryTriggerAnomaly(c, false, tick + 500).isEmpty(), "TR cycle " + c + " must not repeat");

   check(disp.tryTrigger(c, false).isPresent(), "DISP cycle " + c + " should trigger once");
   check(disp.tryTrigger(c, false).isEmpty(), "DISP cycle " + c + " must not repeat");

   check(ws.tryTrigger(WeatherStationPolicy.defaultSpecs(), c, false).isPresent(), "WS cycle " + c + " should trigger once");
   check(ws.tryTrigger(WeatherStationPolicy.defaultSpecs(), c, false).isEmpty(), "WS cycle " + c + " must not repeat");
  }

  // 3. Serialize -> Deserialize preserves all 10 triggered events without replay leaks
  var dfLoaded = DeadFrequencyPolicy.State.deserialize(df.serialize());
  var trLoaded = TransformerNetworkPolicy.State.deserialize(tr.serialize());
  var dispLoaded = DispatchOfficePolicy.State.deserialize(disp.serialize());
  var wsLoaded = WeatherStationPolicy.State.deserialize(ws.serialize());
  check(dfLoaded.triggered().size() == 10, "DF persistence lost events");
  check(trLoaded.triggeredAnomalies().size() == 10, "TR persistence lost events");
  check(dispLoaded.triggered().size() == 10, "DISP persistence lost events");
  check(wsLoaded.triggered().size() == 10, "WS persistence lost events");

  // 4. Full reset restores clean baseline for new playthrough
  dfLoaded.reset();
  trLoaded.reset();
  dispLoaded.reset();
  wsLoaded.reset();
  dir.reset();
  check(dfLoaded.triggered().isEmpty() && dfLoaded.currentMode() == DeadFrequencyPolicy.ReceiverMode.OFF, "DF reset failed");
  check(trLoaded.triggeredAnomalies().isEmpty() && trLoaded.mode() == TransformerNetworkPolicy.Mode.DEENERGIZED, "TR reset failed");
  check(dispLoaded.triggered().isEmpty() && dispLoaded.phone() == DispatchOfficePolicy.INITIAL_PHONE
   && dispLoaded.mugSteaming() == DispatchOfficePolicy.INITIAL_MUG_STEAMING
   && dispLoaded.mapRoute() == DispatchOfficePolicy.INITIAL_MAP_ROUTE
   && dispLoaded.boardShift() == DispatchOfficePolicy.INITIAL_BOARD_SHIFT, "DISP reset failed");
  check(wsLoaded.triggered().isEmpty() && wsLoaded.lastCycle() == 0, "WS reset failed");

  // 5. Reconnect during finale & replay gate checks using existing policies
  check(DuoReliabilityPolicy.shouldSendEndTitleOnReconnect("S1", 0, true, true), "S1 reconnect must resend EndTitle");
  check(DuoReliabilityPolicy.shouldSendEndTitleOnReconnect("S2", 0, true, true), "S2 reconnect must resend EndTitle");
  check(!DuoReliabilityPolicy.shouldSendEndTitleOnReconnect("S1", 10, true, true), "During credits closingTicks>0 must not show EndTitle yet");
  check(SoloReplayPolicy.allowed("S1", 0, true, false, true, true, true, true, false), "SOLO S1 replay must be allowed");
  check(!SoloReplayPolicy.allowed("S1", 5, true, false, true, true, true, true, false), "Replay blocked while closingTicks>0");

  System.out.println("PASS Session02LifecycleTest: pause contract, 10-cycle no-repeat, persistence, reset, finale reconnect");
 }
}
