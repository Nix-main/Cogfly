package dev.ambershadow.cogfly.elements.settings;

import dev.ambershadow.cogfly.Cogfly;
import dev.ambershadow.cogfly.elements.SettingsDialog;

import javax.swing.*;

public class DefaultSaveFolderElement extends SettingsElement {
    public DefaultSaveFolderElement(SettingsDialog parent) {
        JLabel label = new JLabel("Save Subfolder Name");
        JTextField textField = new JTextField(12);

        textField.addActionListener(_ -> parent.update(s -> s.saveFolderName = textField.getText()));
        textField.setText(Cogfly.settings.saveFolderName);
        label.setToolTipText("If there are multiple folders of Silksong save files, this chooses which one to open by default. Leave empty for default behavior.");
        add(label, textField);
    }
}
