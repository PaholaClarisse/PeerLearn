package com.peerlearn.ui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Liste des règles du mot de passe qui se coche pendant la saisie. C'est une simple aide visuelle :
 * le backend (util.ValidationMdp) reste la référence, les critères ci-dessous sont les mêmes.
 * Chaque règle est dite par son texte et par son pictogramme (rond vide ou coche), pas seulement par la couleur.
 */
public class ChecklistMdp extends JPanel {

    /** Mêmes caractères spéciaux que util.ValidationMdp. */
    private static final String SPECIAUX = "!@#$%^&*()_+-=<>?";

    private final ChampMotDePasse champ;
    private final JLabel[] lignes = new JLabel[5];
    private final String[] textes = {
        "Au moins 8 caractères",
        "Une minuscule",
        "Une majuscule",
        "Un chiffre",
        "Un caractère spécial : " + espaces(SPECIAUX)
    };

    public ChecklistMdp(ChampMotDePasse champ) {
        this.champ = champ;
        setOpaque(false);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        for (int i = 0; i < lignes.length; i++) {
            lignes[i] = new JLabel(textes[i]);
            lignes[i].setFont(Theme.police(12));
            lignes[i].setIconTextGap(8);
            lignes[i].setAlignmentX(LEFT_ALIGNMENT);
            add(lignes[i]);
        }
        champ.getChamp().getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { maj(); }
            @Override public void removeUpdate(DocumentEvent e) { maj(); }
            @Override public void changedUpdate(DocumentEvent e) { maj(); }
        });
        maj();
    }

    private static String espaces(String s) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) sb.append(c).append(' ');
        return sb.toString().trim();
    }

    /** Recalcule les cinq règles à partir du texte actuel du champ. */
    public void maj() {
        char[] mdp = champ.getPassword();
        boolean[] ok = new boolean[5];
        ok[0] = mdp.length >= 8;
        for (char c : mdp) {
            if (Character.isLowerCase(c)) ok[1] = true;
            if (Character.isUpperCase(c)) ok[2] = true;
            if (Character.isDigit(c)) ok[3] = true;
            if (SPECIAUX.indexOf(c) >= 0) ok[4] = true;
        }
        java.util.Arrays.fill(mdp, ' ');
        for (int i = 0; i < lignes.length; i++) {
            lignes[i].setIcon(new Pastille(ok[i]));
            lignes[i].setForeground(ok[i] ? Theme.SUCCES : Theme.TEXTE_DISCRET);
            lignes[i].setFont(Theme.police(12, ok[i] ? Font.BOLD : Font.PLAIN));
        }
        repaint();
    }

    /** Rond vide (règle pas encore respectée) ou rond plein avec une coche (règle respectée). */
    private static final class Pastille implements Icon {
        private final boolean ok;

        Pastille(boolean ok) {
            this.ok = ok;
        }

        @Override
        public void paintIcon(Component c, Graphics g0, int x, int y) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.translate(x, y);
            if (ok) {
                g.setColor(Theme.SUCCES);
                g.fillOval(0, 0, 14, 14);
                g.setColor(Color.WHITE);
                g.setStroke(new java.awt.BasicStroke(1.8f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
                g.drawPolyline(new int[] {3, 6, 11}, new int[] {7, 10, 4}, 3);
            } else {
                g.setColor(Theme.BORDURE_FORTE);
                g.setStroke(new java.awt.BasicStroke(1.5f));
                g.drawOval(1, 1, 12, 12);
            }
            g.dispose();
        }

        @Override
        public int getIconWidth() {
            return 14;
        }

        @Override
        public int getIconHeight() {
            return 14;
        }
    }
}
