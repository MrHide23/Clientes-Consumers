package es.uv.etse.pgs.cliente.busines;

import java.util.ArrayList;

public class FactoryThumbSessiones {
    ArrayList<ThumbsSessione> thumbSessions;
    
    public FactoryThumbSessiones(){
        thumbSessions = new ArrayList<>();
    }
    
    public ArrayList<ThumbsSessione> getThumbSessions(String idSesion) {
        ThumbsSessione ts1 = new ThumbsSessione("idSesion");
        thumbSessions.add(ts1);
        return thumbSessions;
    }

    public ArrayList<String> getThumbsSession(String idSession){
        ThumbsSessione thumbs = thumbSessions.stream().filter(ts -> ts.getSessionId().equals(idSession)).findFirst().orElse(null);
        return thumbs.getnThumbs();
    }

    public void addThumbsSession(String idSession, String thumbUrl){
        ThumbsSessione thumbs = thumbSessions.stream().filter(ts -> ts.getSessionId().equals(idSession)).findFirst().orElse(null);
       
        if(thumbs == null){
            thumbs = new ThumbsSessione(idSession);
            thumbs.addThumbsSession(thumbUrl);
            thumbSessions.add(thumbs);
            return;
        }
        
        thumbs.addThumbsSession(thumbUrl);
    }


    public ArrayList<ThumbsSessione> getThumbSessions() {
        return thumbSessions;
    }

}