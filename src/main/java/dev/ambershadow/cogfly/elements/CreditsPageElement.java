package dev.ambershadow.cogfly.elements;

import dev.ambershadow.cogfly.Cogfly;

import javax.swing.*;
import java.awt.*;

public class CreditsPageElement extends JPanel  {
    public CreditsPageElement() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        JScrollPane pane = new JScrollPane(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        JLabel[] label = new JLabel[]{
                new JLabel("Primary Development - Nix"),
                new JLabel("Other contributors - FabBeyond, jakobhellerman, elijw, Hien Ngo, abus-sh"),
                new JLabel("Main page icon/art - JngoCreates"),
                new JLabel("Pictures of Reese the cat - Slaurent")
        };
        JLabel h = new JLabel("Development");
        h.setFont(h.getFont().deriveFont(40f).deriveFont(Font.BOLD));
        h.setAlignmentX(CENTER_ALIGNMENT);
        add(h);
        for (JLabel l : label) {
            l.setAlignmentX(CENTER_ALIGNMENT);
            l.setFont(l.getFont().deriveFont(20f));
            add(l);
        }
        JLabel v = new JLabel("Patreon Supporters");
        v.setFont(v.getFont().deriveFont(40f).deriveFont(Font.BOLD));
        v.setAlignmentX(CENTER_ALIGNMENT);
        add(v);
        for (String supporter : Cogfly.supporters) {
            JLabel s = new JLabel(supporter);
            s.setFont(s.getFont().deriveFont(20f));
            s.setAlignmentX(CENTER_ALIGNMENT);
            add(s);
        }
        pane.setViewportView(this);
    }
}
