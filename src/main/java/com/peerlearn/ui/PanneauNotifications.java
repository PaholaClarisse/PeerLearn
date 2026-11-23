package com.peerlearn.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import modele.Notification;
import modele.Utilisateur;
import service.GestionTutorat;

/**
 * Onglet commun aux trois rôles : notifications enregistrées en base, avec suppression d'une
 * notification précise ou de toutes les notifications déjà lues (les non lues ne sont jamais supprimées).
 * <p>
 * Les notifications affichées comme « Nouveau » sont marquées lues quand on quitte l'onglet (et non à
 * l'ouverture) : ainsi « Supprimer les notifications lues » ne supprime que ce que l'utilisateur voit
 * comme déjà lu.
 */
public class PanneauNotifications extends JPanel implements Actualisable, Quittable {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm");

    private final GestionTutorat service;
    private final Utilisateur connecte;
    private final JPanel lignes = new JPanel();
    private final JLabel resume = Style.aide(" ");
    private final JLabel vide = new JLabel("Aucune notification pour l'instant.", JLabel.CENTER);
    private final Bouton boutonLues = new Bouton("Supprimer les notifications lues").danger();
    private final Bouton boutonActualiser = new Bouton("Actualiser");
    private ArrayList<Notification> affichees = new ArrayList<>();
    private Runnable apresLecture = () -> { };

    public PanneauNotifications(GestionTutorat service, Utilisateur connecte) {
        this.service = service;
        this.connecte = connecte;
        setLayout(new BorderLayout(0, 10));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(12, 28, 12, 28));

        JPanel haut = new JPanel(new BorderLayout(12, 0));
        haut.setOpaque(false);
        haut.add(resume, BorderLayout.WEST);
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        boutons.setOpaque(false);
        boutons.add(boutonLues);
        boutons.add(boutonActualiser);
        haut.add(boutons, BorderLayout.EAST);
        add(haut, BorderLayout.NORTH);

        lignes.setLayout(new BoxLayout(lignes, BoxLayout.Y_AXIS));
        lignes.setBackground(Color.WHITE);
        JPanel enveloppe = new JPanel(new BorderLayout());
        enveloppe.setBackground(Color.WHITE);
        enveloppe.add(lignes, BorderLayout.NORTH);
        JScrollPane defilement = Style.defiler(enveloppe);
        defilement.getVerticalScrollBar().setUnitIncrement(16);
        add(defilement, BorderLayout.CENTER);

        vide.setFont(Theme.police(13));
        vide.setForeground(Theme.TEXTE_DISCRET);
        vide.setBorder(BorderFactory.createEmptyBorder(40, 0, 40, 0));

        JLabel aide = Style.aide("Les notifications « Nouveau » sont marquées comme lues quand vous quittez cet onglet.");
        add(aide, BorderLayout.SOUTH);

        boutonLues.setEnabled(false);
        boutonLues.addActionListener(e -> supprimerLues());
        boutonActualiser.addActionListener(e -> charger());
    }

    /** Appelé quand le nombre de notifications non lues a changé (pour remettre le compteur à jour). */
    public void setApresLecture(Runnable r) {
        this.apresLecture = r == null ? () -> { } : r;
    }

    @Override
    public void actualiser() {
        charger();
    }

    /** L'utilisateur quitte l'onglet : ce qu'il a vu est maintenant lu. */
    @Override
    public void quitter() {
        boolean aDesNonLues = affichees.stream().anyMatch(n -> !n.isLue());
        if (!aDesNonLues) return;
        Taches.executerSilencieux(() -> { service.marquerNotificationsLues(connecte); return null; },
                r -> apresLecture.run());
    }

    public void charger() {
        Taches.executer(this, () -> service.mesNotificationsDetaillees(connecte), (ArrayList<Notification> liste) -> {
            ArrayList<Notification> copie = new ArrayList<>(liste);
            // les plus récentes en premier
            copie.sort((a, b) -> {
                int c = comparer(b.getDateEnvoi(), a.getDateEnvoi());
                return c != 0 ? c : Integer.compare(b.getId(), a.getId());
            });
            afficher(copie);
        });
    }

    private static int comparer(LocalDateTime x, LocalDateTime y) {
        if (x == null || y == null) return x == y ? 0 : (x == null ? -1 : 1);
        return x.compareTo(y);
    }

    // ------------------------------------------------------------ affichage

    private void afficher(ArrayList<Notification> liste) {
        affichees = liste;
        lignes.removeAll();
        long nonLues = liste.stream().filter(n -> !n.isLue()).count();
        long lues = liste.size() - nonLues;
        if (liste.isEmpty()) {
            lignes.add(vide);
            resume.setText(" ");
        } else {
            for (Notification n : liste) lignes.add(ligne(n));
            resume.setText(liste.size() + (liste.size() > 1 ? " notifications, " : " notification, ")
                    + nonLues + (nonLues > 1 ? " non lues" : " non lue"));
        }
        boutonLues.setEnabled(lues > 0);
        boutonLues.setToolTipText(lues > 0 ? null : "Aucune notification lue à supprimer.");
        lignes.revalidate();
        lignes.repaint();
    }

    private JPanel ligne(Notification n) {
        JPanel l = new JPanel(new BorderLayout(12, 0));
        l.setBackground(Color.WHITE);
        l.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDURE),
                BorderFactory.createEmptyBorder(12, 16, 12, 12)));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel texte = new JPanel();
        texte.setOpaque(false);
        texte.setLayout(new BoxLayout(texte, BoxLayout.Y_AXIS));

        JPanel meta = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        meta.setOpaque(false);
        meta.setAlignmentX(Component.LEFT_ALIGNMENT);
        if (!n.isLue()) {
            JLabel nouveau = new JLabel("Nouveau");
            nouveau.setOpaque(true);
            nouveau.setBackground(Theme.ACCENT_CLAIR);
            nouveau.setForeground(Theme.ACCENT_FONCE);
            nouveau.setFont(Theme.police(11, Font.BOLD));
            nouveau.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
            meta.add(nouveau);
            meta.add(javax.swing.Box.createHorizontalStrut(8));
        }
        String date = n.getDateEnvoi() == null ? "" : n.getDateEnvoi().format(FORMAT);
        JLabel d = Style.aide(date);
        meta.add(d);
        texte.add(meta);
        texte.add(javax.swing.Box.createVerticalStrut(4));

        JLabel message = new JLabel("<html><body style='width:520px'>" + html(n.getMessage()) + "</body></html>");
        message.setFont(Theme.police(13, n.isLue() ? Font.PLAIN : Font.BOLD));
        message.setForeground(Theme.TEXTE);
        message.setAlignmentX(Component.LEFT_ALIGNMENT);
        texte.add(message);
        l.add(texte, BorderLayout.CENTER);

        Bouton supprimer = new Bouton("Supprimer");
        supprimer.getAccessibleContext().setAccessibleName("Supprimer cette notification");
        supprimer.addActionListener(e -> supprimerUne(n));
        JPanel droite = new JPanel(new BorderLayout());
        droite.setOpaque(false);
        droite.add(supprimer, BorderLayout.NORTH);
        l.add(droite, BorderLayout.EAST);

        l.setMaximumSize(new Dimension(Integer.MAX_VALUE, l.getPreferredSize().height));
        return l;
    }

    private static String html(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
    }

    // ------------------------------------------------------------ suppressions

    private void supprimerUne(Notification n) {
        Taches.executer(this, () -> { service.supprimerNotificationPrecise(connecte, n.getId()); return null; },
                r -> {
                    charger();
                    apresLecture.run();
                });
    }

    private void supprimerLues() {
        long nb = affichees.stream().filter(Notification::isLue).count();
        if (nb == 0) return;
        String message = nb + (nb > 1 ? " notifications lues seront supprimées" : " notification lue sera supprimée")
                + " définitivement. Les notifications non lues sont conservées.";
        if (!Dialogue.confirmer(this, "Supprimer les notifications lues", message, "Supprimer", true)) return;
        Taches.executer(this, () -> { service.supprimerNotificationsLues(connecte); return null; },
                r -> {
                    charger();
                    apresLecture.run();
                });
    }
}
