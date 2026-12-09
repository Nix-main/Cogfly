package dev.ambershadow.cogfly.elements;

import dev.ambershadow.cogfly.Cogfly;
import dev.ambershadow.cogfly.elements.profiles.ProfileOpenPageCardElement;
import dev.ambershadow.cogfly.loader.ModData;
import dev.ambershadow.cogfly.profile.Profile;
import dev.ambershadow.cogfly.util.FileUtils;
import dev.ambershadow.cogfly.util.ModUtils;
import dev.ambershadow.cogfly.util.swing.FrameManager;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.List;

public class ModPanelElement extends JPanel {
    private static final HashMap<Profile, ModPanelElement> panels = new HashMap<>();

    public static void redraw(Profile profile) {
        if (panels.containsKey(profile))
            panels.get(profile).redrawPanel();
    }

    public static void redrawAll() {
        panels.values().forEach(ModPanelElement::redrawPanel);
    }

    public static void setProgressBar(Profile profile) {
        if (panels.containsKey(profile))
            panels.get(profile).setProgressBar();
    }
    private final Profile profile;
    private final JTextField searchField;
    private final JPanel buttonsPanel;
    private Cogfly.SortingType current;
    private String currentDirection = "descending";
    private final JScrollPane scrollPane;
    private final JCheckBox showInstalled;

    private final ProfileOpenPageCardElement card;
    public ModPanelElement(Profile profile, ProfileOpenPageCardElement card) {
        super(new BorderLayout());
        this.profile = profile;
        this.card = card;
        panels.put(profile, this);
        setBorder(BorderFactory.createEmptyBorder());
        setPreferredSize(new Dimension(1100, 525));
        JPanel searchPanel = new JPanel(new BorderLayout(5, 0));

        JPanel sortingPanel = new JPanel();
        sortingPanel.setLayout(new FlowLayout(FlowLayout.RIGHT, 5, 0));

        searchField = new JTextField();
        searchField.setToolTipText("Search mods...");

        JComboBox<String> sortingOrder = new JComboBox<>();
        sortingOrder.addItem("Name");
        sortingOrder.addItem("Downloads");
        sortingOrder.addItem("Date Created");
        sortingOrder.addItem("Date Updated");
        sortingOrder.setSelectedIndex(0);
        current = Cogfly.SortingType.values()[0];

        showInstalled = new JCheckBox("Show Installed");
        showInstalled.addActionListener(_ -> redrawPanel());

        JComboBox<String> sortingDirection = new JComboBox<>();
        sortingDirection.addItem("Ascending");
        sortingDirection.addItem("Descending");
        sortingDirection.setSelectedIndex(1);

        sortingPanel.add(sortingDirection);
        sortingPanel.add(sortingOrder);
        sortingPanel.add(showInstalled);

        searchPanel.add(searchField, BorderLayout.CENTER);
        searchPanel.add(sortingPanel, BorderLayout.EAST);

        searchPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        buttonsPanel = new JPanel();
        buttonsPanel.setLayout(new BoxLayout(buttonsPanel, BoxLayout.Y_AXIS));

        buttonsPanel.setBorder(
                BorderFactory.createEmptyBorder(0, 5, 0, 0)
        );

        sortingOrder.addActionListener(_ -> {
            current = Cogfly.SortingType.values()[sortingOrder.getSelectedIndex()];
            currentDirection = sortingDirection.getSelectedIndex() == 0 ? "Ascending" : "Descending";
            redrawPanel();
        });

        sortingDirection.addActionListener(_ -> {
            current = Cogfly.SortingType.values()[sortingOrder.getSelectedIndex()];
            currentDirection = sortingDirection.getSelectedIndex() == 0 ? "Ascending" : "Descending";
            redrawPanel();
        });

        scrollPane = new JScrollPane(
                buttonsPanel,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
        );
        scrollPane.setBorder(null);

        add(searchPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);


        redrawPanel();

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                filterButtons();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                filterButtons();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                filterButtons();
            }
        });

        searchField.setSize(getSize());
        buttonsPanel.setSize(getSize());
        scrollPane.setSize(getSize());


        Window window = SwingUtilities.getWindowAncestor(FrameManager.getOrCreate().frame);
        if (window != null) {
            window.addComponentListener(new ComponentAdapter() {
                @Override
                public void componentResized(ComponentEvent e) {
                    int wrapWidth = (int) (FrameManager.getOrCreate().frame.getWidth() * 2.0 / 3.0);
                    for (Mod entry : mods.values()) {
                        JTextArea area = entry.descriptionArea;
                        if (area == null) continue;
                        area.setSize(wrapWidth, Short.MAX_VALUE);
                        area.setPreferredSize(new Dimension(wrapWidth, area.getPreferredSize().height));
                    }
                    buttonsPanel.revalidate();
                    buttonsPanel.repaint();
                }
            });
        }
    }

    private final Map<ModData, Mod> mods = new HashMap<>();

    private void refreshButtons(List<ModData> mods) {
        List<ModData> installed = new ArrayList<>();
        if (Cogfly.settings.showInstalledModsOnTop) {
            List<ModData> notInstalled = new ArrayList<>();
            for (ModData mod : mods) {
                if (mod.isInstalled(profile))
                    installed.add(mod);
                else
                    notInstalled.add(mod);
            }
            installed.addAll(notInstalled);
        } else {
            installed.addAll(mods);
        }
        buttonsPanel.removeAll();
        for (ModData mod : installed) {
            if (mod.getAi() && !Cogfly.settings.showAiMods)
                continue;
            Mod entry = this.mods.get(mod);
            if (entry == null) {
                entry = new Mod();
                JPanel modPanel = new JPanel() {
                    @Override
                    public Dimension getMaximumSize() {
                        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
                    }
                };
                modPanel.setLayout(new BoxLayout(modPanel, BoxLayout.Y_AXIS));

                JPanel rowPanel = new JPanel();
                rowPanel.setLayout(new BoxLayout(rowPanel, BoxLayout.X_AXIS));

                JToggleButton toggleButton;
                if (mod.getName().toLowerCase().contains("bepinex")) {
                    toggleButton = new JToggleButton("▼ " + mod.getName().replace("_", " "));
                } else {
                    String name = mod.getName().replace("_", " ");
                    name = Cogfly.settings.modNameSpaces ? name.replaceAll("(?<=[a-z])(?=[A-Z])", " ") : name;
                    toggleButton = new JToggleButton("▼ " + name + (mod.getAi() ? " (AI) " : " "));
                }
                toggleButton.setHorizontalAlignment(SwingConstants.LEFT);
                toggleButton.setAlignmentX(Component.LEFT_ALIGNMENT);
                toggleButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

                JButton installButton = new JButton();
                installButton.setPreferredSize(new Dimension(100, installButton.getPreferredSize().height));
                installButton.setAlignmentY(Component.CENTER_ALIGNMENT);

                JToggleButton enableButton = new JToggleButton();
                enableButton.addActionListener(_ -> {
                    mod.setEnabled(profile, enableButton.isSelected());
                    enableButton.setText(enableButton.isSelected() ? "On" : "Off");
                });

                rowPanel.add(enableButton);
                rowPanel.add(Box.createHorizontalGlue());
                rowPanel.add(toggleButton);
                rowPanel.add(Box.createHorizontalGlue());
                rowPanel.add(installButton);
                rowPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
                modPanel.add(rowPanel);

                JPanel holderPanel = new JPanel();
                holderPanel.setBorder(BorderFactory.createEmptyBorder(2, 10, 2, 10));
                JPanel infoPanel = new JPanel();
                JLabel author = new JLabel("Author: " + mod.getAuthor());
                infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
                JTextArea descArea = new JTextArea(mod.getDescription());
                descArea.setLineWrap(true);
                descArea.setWrapStyleWord(true);
                descArea.setEditable(false);
                descArea.setOpaque(false);
                descArea.setFont(author.getFont());
                descArea.setFocusable(false);
                descArea.setAlignmentX(Component.LEFT_ALIGNMENT);
                infoPanel.add(descArea);
                entry.descriptionArea = descArea;
                infoPanel.add(author);
                JLabel versionLabel = new JLabel("Latest version: " + Optional.ofNullable(ModData.getMod(mod)).map(ModData::getVersionNumber).orElse(mod.getVersionNumber()));
                JLabel installedVersionLabel = new JLabel("Installed version: " + mod.getVersionNumber());
                infoPanel.add(versionLabel);
                if (mod.isInstalled(profile))
                    infoPanel.add(installedVersionLabel);
                infoPanel.add(new JLabel("Total downloads: " + mod.getTotalDownloads()));
                Instant created = Instant.parse(mod.getDateCreated());
                ZoneId userZone = ZoneId.systemDefault();
                ZonedDateTime localCreated = created.atZone(userZone);
                Instant updated = Instant.parse(mod.getDateModified());
                ZonedDateTime localModified = updated.atZone(userZone);
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
                if (!Cogfly.settings.useRelativeTime) {
                    entry.created = new JLabel("Date created: " + localCreated.format(formatter));
                    entry.updated = new JLabel("Date updated: " + localModified.format(formatter));
                } else {
                    Instant now = Instant.now();
                    entry.created = new JLabel("Date created: " + formatRelative(localCreated.toInstant(), now));
                    entry.updated = new JLabel("Date updated: " + formatRelative(localModified.toInstant(), now));
                }
                infoPanel.add(entry.created);
                infoPanel.add(entry.updated);
                if (!mod.getDependencies().isEmpty()) {
                    infoPanel.add(new JLabel(" "));
                    infoPanel.add(new JLabel("Dependencies"));
                }
                for (String string : mod.getDependencies()) {
                    String[] strs = string.trim().replaceAll("_", " ").split("-");
                    JLabel label;
                    if (strs.length > 2) {
                        label = new JLabel("\t• " + strs[strs.length - 2] + " - " + strs[strs.length - 1]);
                    } else {
                        label = new JLabel("\t• " + strs[strs.length - 1]);
                    }
                    label.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 0));
                    infoPanel.add(label);
                }

                JButton open = new JButton("Open Thunderstore Page");
                open.addActionListener(_ -> FileUtils.openURI(mod.getPackageUrl()));
                JButton openWebsite = new JButton("Open Project Website");
                if (mod.getWebsiteUrl() != null)
                    openWebsite.setToolTipText(mod.getWebsiteUrl().toString());
                openWebsite.addActionListener(_ -> FileUtils.openURI(mod.getWebsiteUrl()));

                Box buttonBox = Box.createHorizontalBox();
                if (mod.getPackageUrl() != null)
                    buttonBox.add(open);
                if (mod.getWebsiteUrl() != null) {
                    buttonBox.add(Box.createRigidArea(new Dimension(10, 0)));
                    buttonBox.add(openWebsite);
                }
                buttonBox.setAlignmentX(Component.LEFT_ALIGNMENT);

                infoPanel.add(buttonBox);
                infoPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
                holderPanel.setVisible(false);
                holderPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
                holderPanel.add(infoPanel, BorderLayout.WEST);
                modPanel.add(holderPanel);

                JLabel iconLabel = new JLabel();
                toggleButton.addActionListener(_ -> {
                    if (toggleButton.isSelected()) {
                        if (mod.getIconBytes() != null) {
                            iconLabel.setAlignmentX(Component.RIGHT_ALIGNMENT);
                            iconLabel.setIcon(mod.getIcon());
                            holderPanel.add(iconLabel, BorderLayout.EAST);
                        }
                    } else {
                        holderPanel.remove(iconLabel);
                    }
                    holderPanel.setVisible(toggleButton.isSelected());
                    if (toggleButton.isSelected()) {
                        toggleButton.setText(toggleButton.getText().replace('▼', '▲'));
                    } else {
                        toggleButton.setText(toggleButton.getText().replace('▲', '▼'));
                    }
                });

                installButton.addActionListener(_ -> {
                    if (mod.isInstalled(profile) && !mod.isOutdated(profile)) ModUtils.removeMod(mod, profile);
                    else ModUtils.downloadLatestMod(mod, profile, true).whenComplete((_, _) -> update(mod, ModPanelElement.this.mods.get(mod)));
                    filterButtons();
                });

                entry.modPanel = modPanel;
                entry.installButton = installButton;
                entry.enableButton = enableButton;
                entry.toggleButton = toggleButton;
                entry.version = installedVersionLabel;

                update(mod, entry);
                SwingUtilities.invokeLater(() -> scrollPane.getViewport().setViewPosition(new Point(0, 0)));
                this.mods.put(mod, entry);
            } else {
                update(mod, entry);
            }

            buttonsPanel.add(entry.modPanel);
            buttonsPanel.add(Box.createVerticalStrut(5));
        }

        buttonsPanel.revalidate();
        buttonsPanel.repaint();
    }
    private void update(ModData mod, Mod entry) {
        boolean installedNow = mod.isInstalled(profile);
        entry.installButton.setText(installedNow ? (mod.isOutdated(profile) ? "Update" : "Uninstall") : "Install");
        boolean enabled = mod.isEnabled(profile);
        entry.enableButton.setSelected(enabled);
        entry.enableButton.setText(enabled ? "On" : "Off");
        entry.enableButton.setEnabled(installedNow);
        entry.version.setText("Installed version: " + mod.getVersionNumber());
        if (mod.isInstalled(profile))
            entry.version.setText("Installed version: " + mod.getVersionNumber());
        else
            entry.version.setText("");
        Instant created = Instant.parse(mod.getDateCreated());
        ZoneId userZone = ZoneId.systemDefault();
        ZonedDateTime localCreated = created.atZone(userZone);
        Instant updated = Instant.parse(mod.getDateModified());
        ZonedDateTime localModified = updated.atZone(userZone);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        if (mod.isManual()) {
            entry.created.setVisible(false);
            entry.updated.setVisible(false);
        }
        if (!Cogfly.settings.useRelativeTime) {
            entry.created.setText("Date created: " + localCreated.format(formatter));
            entry.updated.setText("Date updated: " + localModified.format(formatter));
        } else {
            Instant now = Instant.now();
            entry.created.setText("Date created: " + formatRelative(localCreated.toInstant(), now));
            entry.updated.setText("Date updated: " + formatRelative(localModified.toInstant(), now));
        }

        entry.toggleButton.setFont(entry.toggleButton.getFont().deriveFont((float)Cogfly.settings.modFontSize));
        entry.toggleButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, entry.toggleButton.getPreferredSize().height));
        entry.installButton.setMaximumSize(new Dimension(entry.installButton.getMaximumSize().width, entry.toggleButton.getPreferredSize().height));
        entry.enableButton.setMaximumSize(new Dimension(entry.enableButton.getMaximumSize().width, entry.toggleButton.getPreferredSize().height));
    }

    private void filterButtons() {
        String query = searchField.getText().toLowerCase();
        List<ModData> filtered = new ArrayList<>();
        for (ModData mod : Cogfly.sortList(current, currentDirection, profile, showInstalled.isSelected())) {
            if (mod.getName().replaceAll(" ", "")
                    .toLowerCase().contains(query.replaceAll(" ", ""))) {
                filtered.add(mod);
            }
        }
        refreshButtons(filtered);
    }

    private void redrawPanel() {
        setProgressBar();
        scrollPane.getVerticalScrollBar().setUnitIncrement(Cogfly.settings.scrollingIncrement);
        String query = searchField.getText();
        if (query.isEmpty())
            refreshButtons(Cogfly.sortList(current, currentDirection, profile, showInstalled.isSelected()));
        else
            filterButtons();
    }

    private void setProgressBar() {
        card.setBar(ModUtils.isDownloading(profile));
    }


    // this method is SO UGLY
    public static String formatRelative(Instant then, Instant now) {
        long value;
        String unit;
        long minutes = ChronoUnit.MINUTES.between(then, now);
        if (minutes < 60) {
            value = minutes;
            unit = "minute";
        } else {
            long hours = ChronoUnit.HOURS.between(then, now);
            if (hours < 24) {
                value = hours;
                unit = "hour";
            } else {
                long days = ChronoUnit.DAYS.between(then, now);
                if (days < 7) {
                    value = days;
                    unit = "day";
                } else if (days < 28) {
                    value = days / 7;
                    unit = "week";
                } else {
                    LocalDate from = then.atZone(ZoneId.systemDefault()).toLocalDate();
                    LocalDate to = now.atZone(ZoneId.systemDefault()).toLocalDate();
                    long months = ChronoUnit.MONTHS.between(from, to);
                    if (months < 12) {
                        value = months; unit = "month";
                    } else {
                        value = ChronoUnit.YEARS.between(from, to);
                        unit = "year";
                    }
                }
            }
        }
        return value + " " + unit + (value == 1 ? "" : "s") + " ago";
    }

    private static class Mod {
        JPanel modPanel;
        JButton installButton;
        JToggleButton enableButton;
        JToggleButton toggleButton;
        JLabel created;
        JTextArea descriptionArea;
        JLabel updated;
        JLabel version;
    }
}