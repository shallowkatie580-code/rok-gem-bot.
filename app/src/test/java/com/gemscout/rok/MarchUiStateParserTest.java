package com.gemscout.rok;
import org.junit.Test;
import static org.junit.Assert.*;
public class MarchUiStateParserTest {
 @Test public void parsesExplicitEnglishStates(){
  String ui="March 1: Available\nMarch 2: Gathering\nMarch 3: Returning\nMarch 4: Marching";
  assertEquals(MarchFleetPlanner.MarchState.AVAILABLE,MarchUiStateParser.parseOne(ui,1));
  assertEquals(MarchFleetPlanner.MarchState.GATHERING,MarchUiStateParser.parseOne(ui,2));
  assertEquals(MarchFleetPlanner.MarchState.RETURNING,MarchUiStateParser.parseOne(ui,3));
  assertEquals(MarchFleetPlanner.MarchState.OUTBOUND,MarchUiStateParser.parseOne(ui,4));
  assertEquals(MarchFleetPlanner.MarchState.UNKNOWN,MarchUiStateParser.parseOne(ui,5));
 }
 @Test public void parsesExplicitArabicStates(){
  assertEquals(MarchFleetPlanner.MarchState.AVAILABLE,MarchUiStateParser.parseOne("المسيرة 1: متاحة",1));
  assertEquals(MarchFleetPlanner.MarchState.GATHERING,MarchUiStateParser.parseOne("المسيرة 2: تجمع",2));
  assertEquals(MarchFleetPlanner.MarchState.RETURNING,MarchUiStateParser.parseOne("المسيرة 3: راجعة",3));
 }
 @Test public void rejectsAmbiguousCounters(){
  assertEquals(MarchFleetPlanner.MarchState.UNKNOWN,MarchUiStateParser.parseOne("Available marches: 3/5",1));
  assertEquals(MarchFleetPlanner.MarchState.UNKNOWN,MarchUiStateParser.parseOne("March 1: busy",1));
 }
}