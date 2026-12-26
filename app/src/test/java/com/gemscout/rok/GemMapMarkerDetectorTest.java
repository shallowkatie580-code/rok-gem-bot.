package com.gemscout.rok;

import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

public class GemMapMarkerDetectorTest {
    @Test public void detectsCompactRedDiamondProposal() {
        int w=40,h=40;
        int[] pixels=new int[w*h];
        java.util.Arrays.fill(pixels,0xFF477A42);
        for(int y=14;y<=24;y++) for(int x=14;x<=24;x++)
            if(Math.abs(x-19)+Math.abs(y-19)<=6) pixels[y*w+x]=0xFFE52B25;
        List<GemMapMarkerDetector.Candidate> found=GemMapMarkerDetector.detect(pixels,w,h,10);
        assertEquals(1,found.size());
        assertTrue(found.get(0).confidence>0.5f);
    }

    @Test public void ignoresGreenMapAndInvalidInput() {
        int[] green=new int[40*40];
        java.util.Arrays.fill(green,0xFF477A42);
        assertTrue(GemMapMarkerDetector.detect(green,40,40,10).isEmpty());
        assertTrue(GemMapMarkerDetector.detect(null,40,40,10).isEmpty());
    }
}
