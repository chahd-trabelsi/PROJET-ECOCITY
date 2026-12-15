package smartwaste.model; // Indique que cette classe appartient au package smartwaste.model.

import smartwaste.data.DataManager;
import smartwaste.util.MetierException;
import smartwaste.util.Validator;

import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Collections;
import java.util.List;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

// abstract : cette classe ne peut pas être instanciée directement.
// implements Serializable : permet de sauvegarder les objets.
public abstract class Utilisateur implements Serializable {

    // Identifiant utilisé pour la sérialisation.
    private static final long serialVersionUID = 1L;

    // Attributs communs aux citoyens et aux administrateurs.
    // protected permet aux classes filles d'y accéder.
    protected int id;
    protected String nom;
    protected String email;
    protected String motDePasse;

    // Constructeur : utilisé pour créer un utilisateur.
    public Utilisateur(String nom, String email, String motDePasse) {

        // Vérifie que le nom n'est pas vide.
        Validator.exigerChamp(nom, "nom");

        // Vérifie que l'adresse email est valide.
        if (!Validator.emailValide(email)) {
            throw new MetierException("Adresse email invalide.");
        }

        // Vérifie que le mot de passe respecte les conditions.
        if (!Validator.motDePasseValide(motDePasse)) {
            throw new MetierException("Le mot de passe doit contenir au moins 6 caractères.");
        }

        // Génère automatiquement un identifiant unique.
        this.id = DataManager.nouvelId();

        // Enregistre le nom sans les espaces inutiles.
        this.nom = nom.trim();

        // Enregistre l'email sans espaces et en minuscules.
        this.email = email.trim().toLowerCase();

        // Hache le mot de passe avant de le sauvegarder.
        this.motDePasse = hacher(motDePasse);
    }

    // Retourne l'identifiant de l'utilisateur.
    public int getId() {
        return id;
    }

    // Retourne le nom de l'utilisateur.
    public String getNom() {
        return nom;
    }

    // Retourne l'email de l'utilisateur.
    public String getEmail() {
        return email;
    }

    public List<Notification> getNotifications() {
        return this instanceof smartwaste.model.interfaces.Notifiable n
                ? DataManager.notificationsDe(n)
                : Collections.emptyList();
    }

    // Vérifie si le mot de passe saisi correspond au mot de passe enregistré.
    public boolean sAuthentifier(String mdp) {

        // Vérifie que le mot de passe n'est pas null,
        // puis compare son hash avec celui qui est enregistré.
        if (mdp == null || motDePasse == null) return false;
        if (motDePasse.startsWith("pbkdf2$")) return verifierPbkdf2(mdp, motDePasse);
        // Migration des comptes enregistrés avec le format SHA-256 historique.
        boolean valide = MessageDigest.isEqual(hexBytes(hacherLegacy(mdp)), hexBytes(motDePasse));
        if (valide) motDePasse = hacher(mdp);
        return valide;
    }

    // Permet de modifier les informations du profil.
    public void modifierProfil(String nom, String email, String mdp) {

        // Vérifie que le nouveau nom n'est pas vide.
        Validator.exigerChamp(nom, "nom");

        // Vérifie que le nouvel email est valide.
        if (!Validator.emailValide(email)) {
            throw new MetierException("Adresse email invalide.");
        }

        // Supprime les espaces et met l'email en minuscules.
        email = email.trim().toLowerCase();

        // Vérifie que cet email n'est pas utilisé par un autre utilisateur.
        if (DataManager.emailExiste(email, this)) {
            throw new MetierException("Cet email est déjà utilisé par un autre compte.");
        }

        // Si le nouveau mot de passe n'est pas vide, on le modifie.
        if (!Validator.champVide(mdp)) {

            // Vérifie que le nouveau mot de passe est valide.
            if (!Validator.motDePasseValide(mdp)) {
                throw new MetierException("Le mot de passe doit contenir au moins 6 caractères.");
            }

            // Hache le nouveau mot de passe avant de le sauvegarder.
            motDePasse = hacher(mdp);
        }

        // Met à jour le nom.
        this.nom = nom.trim();

        // Met à jour l'email.
        this.email = email;
    }

    // Méthode qui transforme un mot de passe en une chaîne hachée.
    protected static String hacher(String texte) {
        byte[] sel = new byte[16];
        new SecureRandom().nextBytes(sel);
        return "pbkdf2$210000$" + hex(sel) + "$" + derive(texte, sel, 210000);
    }

    private static boolean verifierPbkdf2(String texte, String stocke) {
        try {
            String[] parties = stocke.split("\\$");
            int iterations = Integer.parseInt(parties[1]);
            return MessageDigest.isEqual(
                    hexBytes(derive(texte, hexBytes(parties[2]), iterations)),
                    hexBytes(parties[3]));
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private static String derive(String texte, byte[] sel, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(texte.toCharArray(), sel, iterations, 256);
        try {
            return hex(
                    SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                            .generateSecret(spec)
                            .getEncoded());
        } catch (Exception e) {
            throw new IllegalStateException("Hachage de mot de passe indisponible", e);
        } finally {
            spec.clearPassword();
        }
    }

    private static String hacherLegacy(String texte) {

        try {
            // Utilise l'algorithme SHA-256 pour hacher le texte.
            MessageDigest md = MessageDigest.getInstance("SHA-256");

            // Transforme le texte en octets puis calcule son hash.
            byte[] resultat = md.digest(texte.getBytes(StandardCharsets.UTF_8));

            // StringBuilder permet de construire le résultat du hash.
            StringBuilder hash = new StringBuilder();

            // Parcourt chaque octet du résultat.
            for (byte b : resultat) {

                // Transforme chaque octet en caractères hexadécimaux.
                hash.append(String.format("%02x", b));
            }

            // Retourne le mot de passe haché.
            return hash.toString();

        } catch (NoSuchAlgorithmException e) {

            // Signale une erreur si SHA-256 n'est pas disponible.
            throw new IllegalStateException("SHA-256 indisponible", e);
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder out = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) out.append(String.format("%02x", b));
        return out.toString();
    }

    private static byte[] hexBytes(String value) {
        if (value == null || (value.length() & 1) != 0) return new byte[0];
        byte[] out = new byte[value.length() / 2];
        try {
            for (int i = 0; i < out.length; i++)
                out[i] = (byte) Integer.parseInt(value.substring(i * 2, i * 2 + 2), 16);
        } catch (NumberFormatException e) {
            return new byte[0];
        }
        return out;
    }

    // Détermine comment afficher un utilisateur sous forme de texte.
    @Override
    public String toString() {

        // Retourne le nom suivi de l'adresse email.
        return nom + " <" + email + ">";
    }
}
