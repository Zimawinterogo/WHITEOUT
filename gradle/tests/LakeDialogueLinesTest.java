import dev.whiteout.power.LakeDialogueLines;
import java.util.HashSet;
public class LakeDialogueLinesTest {
 public static void main(String[] args){
  var lines=LakeDialogueLines.entries();
  if(lines.size()!=12)throw new AssertionError("Expected twelve lines");
  var ids=new HashSet<String>();
  for(var line:lines){
   if(!ids.add(line.id())||!line.id().matches("lake_[0-9]{2}_[a-z_]+"))
    throw new AssertionError("Invalid or duplicate ID: "+line.id());
   if(!line.text().equals(LakeDialogueLines.defaultText(line.id())))
    throw new AssertionError("Fallback mismatch");
   if(line.text().contains("...")||line.text().contains("…"))
    throw new AssertionError("Unexpected ellipsis in polished line: "+line.id());
  }
  if(LakeDialogueLines.defaultText("unknown")!=null||LakeDialogueLines.isLakeId(null))
   throw new AssertionError("Invalid fallback");
  if(!LakeDialogueLines.defaultText(LakeDialogueLines.TO_SAWMILL).equals("На лесопилке вроде запасной стоял. Опять по этому снегу тащиться."))
   throw new AssertionError("Sawmill dialogue changed");
  if(!LakeDialogueLines.defaultText(LakeDialogueLines.GLASS_FINALE).equals("Стекло! Наверху — эй, ты там?"))
   throw new AssertionError("Finale dialogue changed");
  System.out.println("PASS: 12 polished dialogue IDs, zero ellipses, and fallbacks");
 }
}