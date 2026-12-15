package smartwaste.model;

import smartwaste.model.interfaces.Notifiable;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Notification implements Serializable {
    private static final long serialVersionUID = 1L;

    private String message;
    private LocalDateTime date;
    private boolean lue;
    private Notifiable destinataire;

    public Notification(String message, Notifiable destinataire) {
        this.message = message;
        this.destinataire = destinataire;
        this.date = LocalDateTime.now();
        this.lue = false;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getDate() {
        return date;
    }

    public boolean isLue() {
        return lue;
    }

    public Notifiable getDestinataire() {
        return destinataire;
    }

    public void marquerLue() {
        lue = true;
    }

    @Override
    public String toString() {
        return (lue ? "   " : "● ")
                + date.format(DateTimeFormatter.ofPattern("dd/MM HH:mm"))
                + "  "
                + message;
    }
}
