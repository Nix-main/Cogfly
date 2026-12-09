package dev.ambershadow.cogfly.elements.settings;

import dev.ambershadow.cogfly.Cogfly;
import dev.ambershadow.cogfly.elements.SettingsDialog;

import javax.swing.*;

public class ShowAiModsElement extends SettingsElement {
    public ShowAiModsElement(SettingsDialog parent) {
        JLabel label = new JLabel("Show AI-generated mods");
        JCheckBox checkBox = new JCheckBox();
        checkBox.addActionListener(_ -> parent.update(s -> s.showAiMods = checkBox.isSelected()));
        checkBox.setSelected(Cogfly.settings.showAiMods);
        label.setToolTipText("Allow ai generated mods to appear on the mod list.");
        add(label, checkBox);
    }
}
