package es.uv.etse.pgs.cliente.busines;

import java.util.ArrayList;

public class ThumbsSessione {
    private String sessionId;
    private ArrayList<String> nThumbs;

    public ThumbsSessione(String sessionId) {
        this.sessionId = sessionId;
        this.nThumbs = new ArrayList<>();
    }

    public String getSessionId() {
        return sessionId;
    }

    public ArrayList<String> getnThumbs() {
        return nThumbs;
    }
    public void addThumbsSession(String thumbUrl){
        nThumbs.add(thumbUrl);
    }
    
}
