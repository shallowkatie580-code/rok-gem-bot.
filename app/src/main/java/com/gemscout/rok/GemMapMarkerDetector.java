package com.gemscout.rok;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * Experimental red-gem pixel proposal detector.
 *
 * This is a proposal generator, not a verified classifier: map decorations,
 * UI badges and other red objects can match. A candidate must be confirmed by
 * the deposit popup OCR before any game action is considered.
 */
public final class GemMapMarkerDetector {
    private GemMapMarkerDetector() {}

    public static final class Candidate {
        public final int centerX, centerY, width, height, pixelCount;
        public final float confidence;
        Candidate(int x, int y, int w, int h, int count, float confidence) {
            centerX=x; centerY=y; width=w; height=h; pixelCount=count; this.confidence=confidence;
        }
    }

    public static List<Candidate> detect(int[] argb, int width, int height, int maxCandidates) {
        List<Candidate> out = new ArrayList<>();
        if (argb == null || width <= 0 || height <= 0 || argb.length < width * height || maxCandidates <= 0)
            return out;
        boolean[] seen = new boolean[width * height];
        int[] queue = new int[width * height];
        int minPixels = Math.max(5, (width * height) / 180000);
        int maxPixels = Math.max(minPixels + 1, (width * height) / 35);
        for (int start=0; start<argb.length && out.size()<maxCandidates; start++) {
            if (seen[start] || !isGemRed(argb[start])) continue;
            int head=0, tail=0, minX=width, minY=height, maxX=0, maxY=0;
            seen[start]=true; queue[tail++]=start;
            while (head<tail) {
                int index=queue[head++], x=index%width, y=index/width;
                minX=Math.min(minX,x); maxX=Math.max(maxX,x);
                minY=Math.min(minY,y); maxY=Math.max(maxY,y);
                for (int dy=-1;dy<=1;dy++) for (int dx=-1;dx<=1;dx++) {
                    if (dx==0 && dy==0) continue;
                    int nx=x+dx, ny=y+dy;
                    if (nx<0 || ny<0 || nx>=width || ny>=height) continue;
                    int ni=ny*width+nx;
                    if (!seen[ni] && isGemRed(argb[ni])) { seen[ni]=true; queue[tail++]=ni; }
                }
            }
            int bw=maxX-minX+1, bh=maxY-minY+1;
            if (tail<minPixels || tail>maxPixels || bw<3 || bh<3) continue;
            float ratio=bw/(float)bh;
            if (ratio<0.48f || ratio>2.05f) continue;
            float density=tail/(float)(bw*bh);
            float shape=1f-Math.min(1f,Math.abs(1f-ratio));
            float confidence=Math.min(0.95f,0.48f + 0.30f*density + 0.17f*shape);
            out.add(new Candidate((minX+maxX)/2,(minY+maxY)/2,bw,bh,tail,confidence));
        }
        return out;
    }

    private static boolean isGemRed(int color) {
        int r=(color>>16)&255, g=(color>>8)&255, b=color&255;
        return r>=105 && r>g*1.32 && r>b*1.22 && g<190 && b<190;
    }
}
