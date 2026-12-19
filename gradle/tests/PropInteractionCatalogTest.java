import dev.whiteout.power.DispatchOfficePolicy;
import dev.whiteout.power.PropInteractionCatalog;

public final class PropInteractionCatalogTest {
 private static void assertTrue(boolean cond, String msg) {
  if (!cond) throw new AssertionError(msg);
 }

 public static void main(String[] args) {
  for (int c = 1; c <= 10; c++) {
   assertTrue(!PropInteractionCatalog.radio(c, true).actionBar().isBlank(), "radio powered C" + c);
   assertTrue(!PropInteractionCatalog.radio(c, false).actionBar().isBlank(), "radio unpowered C" + c);
   assertTrue(!PropInteractionCatalog.transformer(c, true, false).actionBar().isBlank(), "transformer on C" + c);
   assertTrue(!PropInteractionCatalog.transformer(c, true, true).actionBar().isBlank(), "transformer fault C" + c);
   assertTrue(!PropInteractionCatalog.mug(c, true).actionBar().isBlank(), "mug hot C" + c);
   assertTrue(!PropInteractionCatalog.mug(c, false).actionBar().isBlank(), "mug cold C" + c);
   for (var ps : DispatchOfficePolicy.PhoneState.values()) {
    assertTrue(!PropInteractionCatalog.phone(c, ps).actionBar().isBlank(), "phone " + ps + " C" + c);
   }
   for (var mr : DispatchOfficePolicy.MapRouteState.values()) {
    assertTrue(!PropInteractionCatalog.map(c, mr).actionBar().isBlank(), "map " + mr + " C" + c);
   }
   for (int shift = 0; shift <= 3; shift++) {
    assertTrue(!PropInteractionCatalog.board(c, shift).actionBar().isBlank(), "board " + shift + " C" + c);
   }
  }
  System.out.println("PASS PropInteractionCatalogTest");
 }
}
