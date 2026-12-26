package com.gemscout.rok;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
/** Parses only explicit per-march labels; ambiguous global counters remain UNKNOWN. */
public final class MarchUiStateParser {
 private static final Pattern EN=Pattern.compile("(?:march|army)\\s*#?\\s*([1-5])\\s*[:：-]?\\s*(available|idle|gathering|returning|marching|outbound)",Pattern.CASE_INSENSITIVE);
 private static final Pattern AR=Pattern.compile("(?:المسيرة|المسير|الجيش)\\s*#?\\s*([1-5])\\s*[:：-]?\\s*(متاحة|متاح|فارغة|تجمع|جمع|راجعة|عائدة|منطلقة|في الطريق)");
 private MarchUiStateParser(){}
 public static MarchFleetPlanner.MarchState parseOne(String text,int id){
  if(text==null||id<1||id>5)return MarchFleetPlanner.MarchState.UNKNOWN;
  Matcher m=EN.matcher(text); while(m.find())if(Integer.parseInt(m.group(1))==id)return english(m.group(2));
  m=AR.matcher(text); while(m.find())if(Integer.parseInt(m.group(1))==id)return arabic(m.group(2));
  return MarchFleetPlanner.MarchState.UNKNOWN;
 }
 private static MarchFleetPlanner.MarchState english(String s){
  switch(s.toLowerCase(Locale.ROOT)){
   case "available":case "idle":return MarchFleetPlanner.MarchState.AVAILABLE;
   case "gathering":return MarchFleetPlanner.MarchState.GATHERING;
   case "returning":return MarchFleetPlanner.MarchState.RETURNING;
   case "marching":case "outbound":return MarchFleetPlanner.MarchState.OUTBOUND;
   default:return MarchFleetPlanner.MarchState.UNKNOWN;
  }
 }
 private static MarchFleetPlanner.MarchState arabic(String s){
  switch(s){
   case "متاحة":case "متاح":case "فارغة":return MarchFleetPlanner.MarchState.AVAILABLE;
   case "تجمع":case "جمع":return MarchFleetPlanner.MarchState.GATHERING;
   case "راجعة":case "عائدة":return MarchFleetPlanner.MarchState.RETURNING;
   case "منطلقة":case "في الطريق":return MarchFleetPlanner.MarchState.OUTBOUND;
   default:return MarchFleetPlanner.MarchState.UNKNOWN;
  }
 }
}