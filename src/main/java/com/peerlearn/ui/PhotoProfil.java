package com.peerlearn.ui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.imageio.ImageIO;
import javax.swing.JComponent;

/**
 * Photo de profil ronde. Sans photo (ou si le fichier est introuvable), affiche les initiales.
 * La base ne garde qu'un chemin relatif (ex. uploads/profils/12_20261122.png) : ce fichier doit
 * donc exister sur l'ordinateur qui lance l'application.
 */
public class PhotoProfil extends JComponent {

    /** Dossier où l'interface copie les photos choisies (relatif au dossier de lancement). */
    public static final String DOSSIER = "uploads/profils";

    private final int taille;
    private BufferedImage image;
    private String initiales = "?";

    public PhotoProfil(int taille) {
        this.taille = taille;
        setPreferredSize(new Dimension(taille, taille));
        setMinimumSize(new Dimension(taille, taille));
        setMaximumSize(new Dimension(taille, taille));
    }

    public void setInitiales(String prenom, String nom) {
        StringBuilder sb = new StringBuilder();
        if (prenom != null && !prenom.isBlank()) sb.append(Character.toUpperCase(prenom.trim().charAt(0)));
        if (nom != null && !nom.isBlank()) sb.append(Character.toUpperCase(nom.trim().charAt(0)));
        initiales = sb.length() == 0 ? "?" : sb.toString();
        repaint();
    }

    /** Image déjà lue (voir lire) ou null pour revenir aux initiales. */
    public void setImage(BufferedImage image) {
        this.image = image;
        repaint();
    }

    /** Lit un fichier image ; renvoie null s'il n'existe pas ou n'est pas lisible. À appeler hors du thread Swing. */
    public static BufferedImage lire(String chemin) {
        if (chemin == null || chemin.isBlank()) return null;
        File f = resoudre(chemin);
        try {
            return f.isFile() ? ImageIO.read(f) : null;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    public static BufferedImage lire(File f) {
        try {
            return f != null && f.isFile() ? ImageIO.read(f) : null;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    /** Un chemin relatif est cherché à partir du dossier de lancement de l'application. */
    public static File resoudre(String chemin) {
        File f = new File(chemin);
        return f.isAbsolute() ? f : new File(System.getProperty("user.dir"), chemin);
    }

    /**
     * Copie la photo choisie dans uploads/profils/ et renvoie le chemin relatif à enregistrer en base.
     * À appeler hors du thread Swing.
     */
    public static String copier(File source, int idUser) throws IOException {
        String nom = source.getName();
        int point = nom.lastIndexOf('.');
        String extension = point < 0 ? "" : nom.substring(point).toLowerCase(Locale.ROOT);
        String horodatage = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String relatif = DOSSIER + "/" + idUser + "_" + horodatage + extension;
        File cible = resoudre(relatif);
        Files.createDirectories(cible.getParentFile().toPath());
        Files.copy(source.toPath(), cible.toPath(), StandardCopyOption.REPLACE_EXISTING);
        return relatif;
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        if (image != null) {
            g.setClip(new Ellipse2D.Double(0, 0, taille, taille));
            // recadrage centré : la photo remplit le rond sans être déformée
            double echelle = Math.max((double) taille / image.getWidth(), (double) taille / image.getHeight());
            int w = (int) Math.round(image.getWidth() * echelle);
            int h = (int) Math.round(image.getHeight() * echelle);
            g.drawImage(image, (taille - w) / 2, (taille - h) / 2, w, h, null);
            g.setClip(null);
            g.setColor(Theme.BORDURE_FORTE);
            g.drawOval(0, 0, taille - 1, taille - 1);
        } else {
            g.setColor(Theme.ACCENT_CLAIR);
            g.fillOval(0, 0, taille, taille);
            g.setColor(Theme.ACCENT_FONCE);
            g.setFont(Theme.police(taille * 0.36f, Font.BOLD));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(initiales, (taille - fm.stringWidth(initiales)) / 2,
                    (taille - fm.getHeight()) / 2 + fm.getAscent());
        }
        g.dispose();
    }
}
