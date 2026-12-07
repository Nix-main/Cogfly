package dev.ambershadow.cogfly.util;

import dev.ambershadow.cogfly.Cogfly;
import dev.ambershadow.cogfly.util.swing.FrameManager;

import javax.swing.*;
import java.awt.*;
import java.nio.file.Path;

public class SaveSelection {
    public static Path chooseSave(Path[] saveLocations) {
        if (saveLocations.length == 0) {
            return null;
        } else if (saveLocations.length == 1) {
            return saveLocations[0];
        }

        // If there is a possible choice, use the set save ID when possible
        for (Path saveLocation : saveLocations) {
            if (saveLocation.getFileName().toString().equals(Cogfly.settings.saveFolderName)) {
                return saveLocation;
            }
        }

        return showChooseDialog(saveLocations);
    }

    private static Path showChooseDialog(Path[] saveLocations) {
        JPanel prompt = new JPanel();
        prompt.setLayout(new BoxLayout(prompt, BoxLayout.Y_AXIS));

        JLabel questionLabel = new JLabel("You have multiple sets of save files. Which one do you want to open?");
        questionLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JCheckBox rememberBox = new JCheckBox("Remember my choice");
        rememberBox.setAlignmentX(Component.LEFT_ALIGNMENT);

        prompt.add(questionLabel);
        prompt.add(rememberBox);

        Path chosenPath = (Path) JOptionPane.showInputDialog(
            FrameManager.getOrCreate().frame,
            prompt,
            "Save File Selection",
            JOptionPane.QUESTION_MESSAGE,
            null,
            saveLocations,
            saveLocations[0]
        );

        if (rememberBox.isSelected() && chosenPath != null) {
            String saveFolderName = chosenPath.getFileName().toString();
            Cogfly.settings.saveFolderName = saveFolderName;
            Cogfly.settings.save();
        }

        return chosenPath;
    }
}
