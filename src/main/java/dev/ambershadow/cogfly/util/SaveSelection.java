package dev.ambershadow.cogfly.util;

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

        return showChooseDialog(saveLocations);
    }

    private static Path showChooseDialog(Path[] saveLocations) {
        JPanel prompt = new JPanel();
        prompt.setLayout(new BoxLayout(prompt, BoxLayout.Y_AXIS));

        JLabel questionLabel = new JLabel("You have multiple sets of save files. Which one do you want to open?");
        questionLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        prompt.add(questionLabel);

        Path chosenPath = (Path) JOptionPane.showInputDialog(
            FrameManager.getOrCreate().frame,
            prompt,
            "Save File Selection",
            JOptionPane.QUESTION_MESSAGE,
            null,
            saveLocations,
            saveLocations[0]
        );

        return chosenPath;
    }
}
