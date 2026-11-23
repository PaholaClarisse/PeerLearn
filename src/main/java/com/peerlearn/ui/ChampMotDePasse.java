package com.peerlearn.ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionListener;
import javax.swing.Icon;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JToggleButton;

/**
 * Champ de mot de passe avec un bouton « œil » pour afficher ou masquer ce qui est tapé.
 * Par défaut le texte est masqué ; la bascule ne perd pas le texte déjà saisi (setEchoChar).
 * Marche avec n'importe quel look (FlatLaf ou Nimbus). Le mot de passe n'est jamais écrit ailleurs
 * que dans le champ.
 */
public class ChampMotDePasse extends JPanel {

    private final JPasswordField champ;
    private final char echoInitial;
    private final JToggleButton oeil = new JToggleButton(new IconeOeil(false));

    public ChampMotDePasse(int colonnes) {
        super(new BorderLayout(4, 0));
        setOpaque(false);
        champ = new JPasswordField(colonnes);
        echoInitial = champ.getEchoChar();
        add(champ, BorderLayout.CENTER);

        oeil.setSelectedIcon(new IconeOeil(true));
        oeil.setFocusable(true);
        oeil.setContentAreaFilled(false);
        oeil.setBorderPainted(false);
        oeil.setOpaque(false);
        oeil.setMargin(new java.awt.Insets(0, 0, 0, 0));
        oeil.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        oeil.setPreferredSize(new Dimension(34, 34));
        oeil.getAccessibleContext().setAccessibleName("Afficher le mot de passe");
        oeil.setToolTipText("Afficher le mot de passe");
        oeil.addActionListener(e -> basculer());
        add(oeil, BorderLayout.EAST);
    }

    private void basculer() {
        boolean visible = oeil.isSelected();
        champ.setEchoChar(visible ? (char) 0 : echoInitial);
        String texte = visible ? "Masquer le mot de passe" : "Afficher le mot de passe";
        oeil.setToolTipText(texte);
        oeil.getAccessibleContext().setAccessibleName(texte);
    }

    /** Remet le champ en mode masqué (à appeler quand on vide le formulaire). */
    public void masquer() {
        if (oeil.isSelected()) {
            oeil.setSelected(false);
            basculer();
        }
    }

    public char[] getPassword() {
        return champ.getPassword();
    }

    public void setText(String texte) {
        champ.setText(texte);
    }

    public JPasswordField getChamp() {
        return champ;
    }

    public void addActionListener(ActionListener l) {
        champ.addActionListener(l);
    }

    @Override
    public boolean requestFocusInWindow() {
        return champ.requestFocusInWindow();
    }

    @Override
    public void setEnabled(boolean actif) {
        super.setEnabled(actif);
        champ.setEnabled(actif);
        oeil.setEnabled(actif);
    }

    /** Œil ouvert (mot de passe masqué : cliquer pour afficher) ou œil barré (mot de passe affiché). */
    private static final class IconeOeil implements Icon {
        private final boolean barre;

        IconeOeil(boolean barre) {
            this.barre = barre;
        }

        @Override
        public void paintIcon(Component c, Graphics g0, int x, int y) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(barre ? Theme.ACCENT : Theme.TEXTE_DISCRET);
            g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.translate(x, y);
            g.drawArc(1, 4, 16, 12, 0, 180);
            g.drawArc(1, 2, 16, 12, 180, 180);
            g.fillOval(6, 6, 6, 6);
            if (barre) {
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(3, 16, 15, 2);
                g.setColor(Theme.ACCENT);
                g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(3, 16, 15, 2);
            }
            g.dispose();
        }

        @Override
        public int getIconWidth() {
            return 18;
        }

        @Override
        public int getIconHeight() {
            return 18;
        }
    }
}
