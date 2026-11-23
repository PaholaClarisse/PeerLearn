package com.peerlearn.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Font;
import java.awt.image.BufferedImage;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import modele.Etudiant;
import modele.Profil;
import service.ProfilService;

/**
 * Fiche en lecture seule du profil d'un autre étudiant (tuteur consulté par un tutoré, tutoré consulté
 * par son tuteur, tuteur consulté par l'administration). Ne lit que via ProfilService.obtenirProfil.
 */
public final class FicheProfil {

    private record Donnees(Profil profil, BufferedImage photo) { }

    private FicheProfil() { }

    public static void afficher(Component parent, ProfilService profils, Etudiant etudiant, String role) {
        Taches.executer(parent, () -> {
            Profil p = profils.obtenirProfil(etudiant.getId());
            return new Donnees(p, p == null ? null : PhotoProfil.lire(p.getPhoto()));
        }, d -> Dialogue.fiche(parent, "Profil de " + Libelles.nom(etudiant), contenu(etudiant, role, d)));
    }

    private static JPanel contenu(Etudiant e, String role, Donnees d) {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setOpaque(false);

        JPanel entete = new JPanel(new BorderLayout(16, 0));
        entete.setOpaque(false);
        PhotoProfil photo = new PhotoProfil(80);
        photo.setInitiales(e.getPrenom(), e.getNom());
        photo.setImage(d.photo());
        entete.add(photo, BorderLayout.WEST);
        JPanel noms = new JPanel();
        noms.setOpaque(false);
        noms.setLayout(new BoxLayout(noms, BoxLayout.Y_AXIS));
        JLabel nom = new JLabel(Libelles.nom(e));
        nom.setFont(Theme.police(16, Font.BOLD));
        nom.setForeground(Theme.TEXTE);
        nom.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel sousTitre = Style.aide(role + ", " + e.getNiveau());
        sousTitre.setAlignmentX(Component.LEFT_ALIGNMENT);
        noms.add(Box.createVerticalGlue());
        noms.add(nom);
        noms.add(sousTitre);
        noms.add(Box.createVerticalGlue());
        entete.add(noms, BorderLayout.CENTER);
        p.add(entete, BorderLayout.NORTH);

        Profil profil = d.profil();
        JPanel corps = new JPanel();
        corps.setOpaque(false);
        corps.setLayout(new BoxLayout(corps, BoxLayout.Y_AXIS));
        if (profil == null) {
            JLabel vide = Style.aide("Ce profil n'a pas encore été complété.");
            vide.setAlignmentX(Component.LEFT_ALIGNMENT);
            corps.add(vide);
        } else {
            corps.add(bloc("Filière", profil.getFiliere()));
            corps.add(Box.createVerticalStrut(12));
            corps.add(bloc("Description", profil.getDescription()));
            if (profil.getDateModification() != null) {
                corps.add(Box.createVerticalStrut(12));
                JLabel maj = Style.aide("Dernière modification : "
                        + profil.getDateModification().format(DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm")));
                maj.setAlignmentX(Component.LEFT_ALIGNMENT);
                corps.add(maj);
            }
        }
        corps.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
        p.add(corps, BorderLayout.CENTER);
        return p;
    }

    private static JPanel bloc(String libelle, String valeur) {
        JPanel b = new JPanel(new BorderLayout(0, 3));
        b.setOpaque(false);
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel l = new JLabel(libelle);
        l.setFont(Theme.police(12, Font.BOLD));
        l.setForeground(Theme.TEXTE_DISCRET);
        JLabel v = new JLabel("<html><body style='width:340px'>" + html(valeur) + "</body></html>");
        v.setFont(Theme.police(13));
        v.setForeground(Theme.TEXTE);
        v.setVerticalAlignment(JLabel.TOP);
        b.add(l, BorderLayout.NORTH);
        b.add(v, BorderLayout.CENTER);
        return b;
    }

    /** Le texte vient de l'utilisateur : on le protège avant de l'afficher dans un JLabel HTML. */
    private static String html(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
    }
}
