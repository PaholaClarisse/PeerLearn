package com.peerlearn.ui;

import java.awt.AWTKeyStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.KeyboardFocusManager;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import javax.swing.BorderFactory;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.text.JTextComponent;
import modele.Etudiant;
import modele.Profil;
import service.ProfilService;
import service.RegleGestionException;

/**
 * Mon profil : « Compléter mon profil » à la première fois, puis « Modifier mon profil ».
 * L'interface ne parle qu'à ProfilService (obtenirProfil / enregistrerProfil). Les règles
 * (description et filière obligatoires, extensions de photo) sont celles du backend, dont on
 * affiche le message tel quel ; les limites de 1000 et 500 caractères sont seulement une aide à la saisie.
 */
public class PanneauProfil extends JPanel implements Actualisable {

    public static final int MAX_DESCRIPTION = 1000;
    public static final int MAX_FILIERE = 500;

    private record Etat(Profil profil, BufferedImage photo) { }

    private final ProfilService profils;
    private final Etudiant connecte;
    private final Runnable apresEnregistrement;

    private final JLabel titre = new JLabel("Mon profil");
    private final JPanel avertissement = new JPanel(new BorderLayout());
    private final PhotoProfil photo = new PhotoProfil(96);
    private final JLabel nomPhoto = Style.aide("Aucune photo");
    private final JTextField filiere = new JTextField(30);
    private final JTextArea description = new JTextArea(7, 30);
    private final JLabel compteurFiliere = Style.aide(" ");
    private final JLabel compteurDescription = Style.aide(" ");
    private final JLabel derniereModification = Style.aide(" ");
    private final Bouton boutonChoisir = new Bouton("Choisir une photo...");
    private final Bouton boutonRetirer = new Bouton("Retirer la photo");
    private final Bouton boutonEnregistrer = new Bouton("Enregistrer").principal();

    /** Chemin relatif de la photo déjà enregistrée en base (null si aucune). */
    private String cheminActuel;
    /** Fichier choisi mais pas encore copié ni enregistré (null si rien de nouveau). */
    private File nouvelleSelection;

    public PanneauProfil(ProfilService profils, Etudiant connecte, Runnable apresEnregistrement) {
        this.profils = profils;
        this.connecte = connecte;
        this.apresEnregistrement = apresEnregistrement == null ? () -> { } : apresEnregistrement;
        setLayout(new BorderLayout());
        setOpaque(false);

        photo.setInitiales(connecte.getPrenom(), connecte.getNom());

        // largeur fixe, hauteur calculée à chaque fois (la bannière d'avertissement apparaît et disparaît)
        JPanel carte = new JPanel(new GridBagLayout()) {
            @Override
            public java.awt.Dimension getPreferredSize() {
                return new java.awt.Dimension(640, super.getPreferredSize().height);
            }
        };
        carte.setBackground(Color.WHITE);
        carte.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDURE),
                BorderFactory.createEmptyBorder(20, 24, 24, 24)));

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.WEST;
        int y = 0;

        titre.setFont(Theme.police(18, Font.BOLD));
        titre.setForeground(Theme.TEXTE);
        c.gridy = y++; c.insets = new Insets(0, 0, 14, 0);
        carte.add(titre, c);

        construireAvertissement();
        c.gridy = y++; c.insets = new Insets(0, 0, 16, 0);
        carte.add(avertissement, c);

        c.gridy = y++; c.insets = new Insets(0, 0, 18, 0);
        carte.add(entetePhoto(), c);

        c.gridy = y++; c.insets = new Insets(0, 0, 4, 0);
        carte.add(etiquette("Filière"), c);
        filiere.putClientProperty("JTextField.placeholderText", "ex. Licence 3 Informatique");
        limiter(filiere, MAX_FILIERE, compteurFiliere);
        c.gridy = y++; c.insets = new Insets(0, 0, 2, 0);
        carte.add(filiere, c);
        c.gridy = y++; c.insets = new Insets(0, 0, 14, 0);
        carte.add(compteurFiliere, c);

        c.gridy = y++; c.insets = new Insets(0, 0, 4, 0);
        carte.add(etiquette("Description"), c);
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        description.setFont(Theme.police(13));
        description.setMargin(new Insets(8, 10, 8, 10));
        // Tab passe au champ suivant (au lieu d'insérer une tabulation dans le texte)
        description.setFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS,
                Collections.singleton(AWTKeyStroke.getAWTKeyStroke(KeyEvent.VK_TAB, 0)));
        description.setFocusTraversalKeys(KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS,
                Collections.singleton(AWTKeyStroke.getAWTKeyStroke(KeyEvent.VK_TAB, KeyEvent.SHIFT_DOWN_MASK)));
        limiter(description, MAX_DESCRIPTION, compteurDescription);
        c.gridy = y++; c.insets = new Insets(0, 0, 2, 0);
        carte.add(Style.defiler(description), c);
        c.gridy = y++; c.insets = new Insets(0, 0, 14, 0);
        carte.add(compteurDescription, c);

        c.gridy = y++; c.insets = new Insets(0, 0, 14, 0);
        carte.add(derniereModification, c);

        JPanel bas = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        bas.setOpaque(false);
        bas.add(boutonEnregistrer);
        c.gridy = y++; c.insets = new Insets(0, 0, 0, 0);
        carte.add(bas, c);

        JPanel haut = new JPanel(new BorderLayout());
        haut.setOpaque(false);
        haut.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));
        JPanel gauche = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        gauche.setOpaque(false);
        gauche.add(carte);
        haut.add(gauche, BorderLayout.NORTH);

        JScrollPane defilement = new JScrollPane(haut);
        defilement.setBorder(BorderFactory.createEmptyBorder());
        defilement.setViewportBorder(BorderFactory.createEmptyBorder());
        defilement.setOpaque(false);
        defilement.getViewport().setOpaque(false);
        defilement.getVerticalScrollBar().setUnitIncrement(16);
        add(defilement, BorderLayout.CENTER);

        boutonChoisir.addActionListener(e -> choisirPhoto());
        boutonRetirer.addActionListener(e -> retirerPhoto());
        boutonEnregistrer.addActionListener(e -> enregistrer());
    }

    // ------------------------------------------------------------ construction

    private void construireAvertissement() {
        avertissement.setBackground(Theme.ACCENT_CLAIR);
        avertissement.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 4, 0, 0, Theme.ACCENT),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)));
        // deux lignes de texte simple (un libellé HTML trop large ferait déborder la carte)
        JPanel texte = new JPanel();
        texte.setOpaque(false);
        texte.setLayout(new javax.swing.BoxLayout(texte, javax.swing.BoxLayout.Y_AXIS));
        JLabel ligne1 = new JLabel("Votre profil n'est pas encore complété.");
        ligne1.setFont(Theme.police(13, Font.BOLD));
        ligne1.setForeground(Theme.TEXTE);
        JLabel ligne2 = new JLabel("Remplissez-le pour accéder à toutes les fonctionnalités de PeerLearn.");
        ligne2.setFont(Theme.police(13));
        ligne2.setForeground(Theme.TEXTE);
        texte.add(ligne1);
        texte.add(ligne2);
        avertissement.add(texte, BorderLayout.CENTER);
        avertissement.setVisible(false);
    }

    private JPanel entetePhoto() {
        JPanel p = new JPanel(new BorderLayout(18, 0));
        p.setOpaque(false);
        p.add(photo, BorderLayout.WEST);

        JPanel textes = new JPanel();
        textes.setOpaque(false);
        textes.setLayout(new javax.swing.BoxLayout(textes, javax.swing.BoxLayout.Y_AXIS));
        JLabel nom = new JLabel(Libelles.nom(connecte));
        nom.setFont(Theme.police(15, Font.BOLD));
        nom.setForeground(Theme.TEXTE);
        nom.setAlignmentX(LEFT_ALIGNMENT);
        JLabel niveau = Style.aide("Étudiant, " + connecte.getNiveau());
        niveau.setAlignmentX(LEFT_ALIGNMENT);
        nomPhoto.setAlignmentX(LEFT_ALIGNMENT);
        textes.add(nom);
        textes.add(niveau);
        textes.add(javax.swing.Box.createVerticalStrut(8));
        textes.add(nomPhoto);
        textes.add(javax.swing.Box.createVerticalStrut(8));
        JPanel boutons = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));
        boutons.setOpaque(false);
        boutons.setAlignmentX(LEFT_ALIGNMENT);
        boutons.add(boutonChoisir);
        boutons.add(boutonRetirer);
        textes.add(boutons);
        p.add(textes, BorderLayout.CENTER);
        return p;
    }

    private static JLabel etiquette(String texte) {
        JLabel l = new JLabel(texte);
        l.setFont(Theme.police(12, Font.BOLD));
        l.setForeground(Theme.TEXTE_DISCRET);
        return l;
    }

    /** Aide à la saisie : bloque la frappe à la limite et affiche « n / max caractères ». */
    private static void limiter(JTextComponent champ, int max, JLabel compteur) {
        ((AbstractDocument) champ.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb, int offset, String s, AttributeSet a) throws BadLocationException {
                replace(fb, offset, 0, s, a);
            }

            @Override
            public void replace(FilterBypass fb, int offset, int longueur, String s, AttributeSet a)
                    throws BadLocationException {
                if (s == null) {
                    super.replace(fb, offset, longueur, s, a);
                    return;
                }
                int place = max - (fb.getDocument().getLength() - longueur);
                if (place <= 0) return;
                super.replace(fb, offset, longueur, s.length() > place ? s.substring(0, place) : s, a);
            }
        });
        DocumentListener maj = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { compter(); }
            @Override public void removeUpdate(DocumentEvent e) { compter(); }
            @Override public void changedUpdate(DocumentEvent e) { compter(); }

            private void compter() {
                compteur.setText(champ.getDocument().getLength() + " / " + max + " caractères");
            }
        };
        champ.getDocument().addDocumentListener(maj);
        maj.changedUpdate(null);
    }

    // ------------------------------------------------------------ chargement

    @Override
    public void actualiser() {
        int id = connecte.getId();
        Taches.executer(this, () -> {
            Profil p = profils.obtenirProfil(id);
            return new Etat(p, p == null ? null : PhotoProfil.lire(p.getPhoto()));
        }, this::remplir);
    }

    private void remplir(Etat etat) {
        Profil p = etat.profil();
        nouvelleSelection = null;
        avertissement.setVisible(p == null);
        titre.setText(p == null ? "Compléter mon profil" : "Modifier mon profil");
        filiere.setText(p == null ? "" : p.getFiliere());
        description.setText(p == null ? "" : p.getDescription());
        description.setCaretPosition(0);
        cheminActuel = p == null ? null : p.getPhoto();
        photo.setImage(etat.photo());
        if (cheminActuel == null) {
            nomPhoto.setText("Aucune photo");
        } else if (etat.photo() == null) {
            nomPhoto.setText("Photo introuvable sur cet ordinateur : " + Fichiers.nom(cheminActuel));
        } else {
            nomPhoto.setText(Fichiers.nom(cheminActuel));
        }
        boutonRetirer.setEnabled(cheminActuel != null);
        if (p != null && p.getDateModification() != null) {
            derniereModification.setText("Dernière modification : "
                    + p.getDateModification().format(DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm")));
        } else {
            derniereModification.setText(" ");
        }
        // la bannière a pu apparaître ou disparaître : on recalcule la mise en page
        revalidate();
        repaint();
    }

    // ------------------------------------------------------------ photo

    private void choisirPhoto() {
        JFileChooser selecteur = new JFileChooser();
        selecteur.setDialogTitle("Choisir une photo de profil");
        selecteur.setAcceptAllFileFilterUsed(false);
        // simple aide : le backend refuse de toute façon une extension interdite
        selecteur.setFileFilter(new FileNameExtensionFilter("Images (PNG, JPG, JPEG)", "png", "jpg", "jpeg"));
        if (selecteur.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File fichier = selecteur.getSelectedFile();
        Taches.executer(this, () -> PhotoProfil.lire(fichier), (BufferedImage image) -> {
            if (image == null) {
                Taches.erreur(this, "Ce fichier n'est pas une image lisible.");
                return;
            }
            nouvelleSelection = fichier;
            photo.setImage(image);
            nomPhoto.setText(fichier.getName() + " (sera enregistrée avec le profil)");
            boutonRetirer.setEnabled(true);
        });
    }

    private void retirerPhoto() {
        nouvelleSelection = null;
        cheminActuel = null;
        photo.setImage(null);
        nomPhoto.setText("Aucune photo");
        boutonRetirer.setEnabled(false);
    }

    // ------------------------------------------------------------ enregistrement

    private void enregistrer() {
        String texte = description.getText();
        String branche = filiere.getText();
        File choix = nouvelleSelection;
        String ancien = cheminActuel;
        int id = connecte.getId();
        boutonEnregistrer.setEnabled(false);
        Taches.executer(this, () -> {
            String chemin = ancien;
            if (choix != null) {
                try {
                    chemin = PhotoProfil.copier(choix, id);
                } catch (IOException e) {
                    throw new RegleGestionException("Impossible de copier la photo dans " + PhotoProfil.DOSSIER
                            + " : " + e.getMessage());
                }
            }
            profils.enregistrerProfil(id, texte, branche, chemin);
            return chemin;
        }, chemin -> {
            Taches.info(this, "Profil enregistré.");
            apresEnregistrement.run();
            actualiser();
        }, () -> boutonEnregistrer.setEnabled(true));
    }
}
