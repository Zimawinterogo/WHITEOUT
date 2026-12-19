import dev.whiteout.power.DispatchOfficePolicy;
import java.util.HashSet;
import java.util.Set;

public final class DispatchOfficePolicyTest {
 private static void check(boolean ok, String msg) {
  if (!ok) throw new AssertionError(msg);
 }

 public static void main(String[] args) {
  check(DispatchOfficePolicy.allEvents().size() == 10, "Expected 10 dispatch office events");
  Set<String> ids = new HashSet<>();
  Set<DispatchOfficePolicy.Prop> usedProps = new HashSet<>();
  for (int c = 1; c <= 10; c++) {
   var e = DispatchOfficePolicy.eventForCycle(c);
   check(e != null, "Missing dispatch event for cycle " + c);
   check(ids.add(e.id()), "Duplicate dispatch event id: " + e.id());
   usedProps.add(e.primaryProp());
  }
  check(usedProps.size() == 4, "All 4 physical props (phone, mug, map, board) must be used");

  DispatchOfficePolicy.State s = new DispatchOfficePolicy.State();
  check(s.tryTrigger(1, true).isEmpty(), "Pause must block dispatch event");
  check(s.tryTrigger(1, false).isPresent(), "Cycle 1 mug event should fire");
  check(s.mugSteaming(), "Mug must be steaming after cycle 1");
  check(s.tryTrigger(1, false).isEmpty(), "Dispatch event must not repeat");

  check(s.tryTrigger(2, false).isPresent(), "Cycle 2 map event should fire");
  check(s.mapRoute() == DispatchOfficePolicy.MapRouteState.ROUTE_1, "Map route must be ROUTE_1");
  check(s.tryTrigger(3, false).isPresent(), "Cycle 3 board event should fire");
  check(s.boardShift() == 1, "Board shift must be 1");
  check(s.tryTrigger(4, false).isPresent(), "Cycle 4 phone event should fire");
  check(s.phone() == DispatchOfficePolicy.PhoneState.RINGING, "Phone must be RINGING");

  // Save/restore
  DispatchOfficePolicy.State loaded = DispatchOfficePolicy.State.deserialize(s.serialize());
  check(loaded.mugSteaming(), "Loaded mug state mismatch");
  check(loaded.mapRoute() == DispatchOfficePolicy.MapRouteState.ROUTE_1, "Loaded map state mismatch");
  check(loaded.boardShift() == 1, "Loaded board state mismatch");
  check(loaded.phone() == DispatchOfficePolicy.PhoneState.RINGING, "Loaded phone state mismatch");
  check(loaded.tryTrigger(2, false).isEmpty(), "Loaded state must keep anti-repeat guard");

  // Reset restores baseline
  loaded.reset();
  check(loaded.phone() == DispatchOfficePolicy.INITIAL_PHONE, "Reset must restore phone");
  check(loaded.mugSteaming() == DispatchOfficePolicy.INITIAL_MUG_STEAMING, "Reset must restore mug");
  check(loaded.mapRoute() == DispatchOfficePolicy.INITIAL_MAP_ROUTE, "Reset must restore map");
  check(loaded.boardShift() == DispatchOfficePolicy.INITIAL_BOARD_SHIFT, "Reset must restore board");
  check(loaded.triggered().isEmpty(), "Reset must clear triggered events");

  System.out.println("PASS DispatchOfficePolicyTest: 10 physical events, all 4 props, pause, persistence, reset");
 }
}
