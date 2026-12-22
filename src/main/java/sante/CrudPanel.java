package sante;

import java.awt.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/** Écran générique : ajouter, consulter, modifier, supprimer, rechercher. */
public class CrudPanel extends JPanel {
    /** type : "T" texte, "O" texte facultatif, "D" date, "H" date et heure,
        "L:a,b" liste fixe, "F:SELECT id, libellé ..." clé étrangère. */
    record Field(String column, String label, String type) {}
    record Item(String id, String label) {
        @Override public String toString() { return label; }
    }

    private final String table;
    private final Field[] fields;
    private final JComponent[] inputs;
    private final DefaultTableModel model;
    private final JTable grid;
    private final JTextField search = new JTextField(20);
    private final List<String[]> rows = new ArrayList<>(); // valeurs brutes affichées
    private String selectedId;

    CrudPanel(String table, Field... fields) {
        super(new BorderLayout(12, 12));
        this.table = table;
        this.fields = fields;
        inputs = new JComponent[fields.length];
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        for (int i = 0; i < fields.length; i++) {
            char t = fields[i].type().charAt(0);
            inputs[i] = (t == 'L' || t == 'F') ? new JComboBox<Item>() : new JTextField(18);
            String hint = t == 'D' ? " (AAAA-MM-JJ)" : t == 'H' ? " (AAAA-MM-JJ HH:MM)" : t == 'O' ? " (facultatif)" : "";
            JLabel label = new JLabel(fields[i].label() + hint);
            label.setLabelFor(inputs[i]);
            form.add(label);
            form.add(inputs[i]);
        }
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        button(buttons, "Ajouter", () -> save(false));
        button(buttons, "Modifier", () -> save(true));
        button(buttons, "Supprimer", this::delete);
        button(buttons, "Vider", this::clear);
        buttons.add(new JLabel("Recherche :"));
        buttons.add(search);
        button(buttons, "Chercher", this::load);
        search.addActionListener(e -> load());

        JPanel top = new JPanel(new BorderLayout());
        top.add(form, BorderLayout.NORTH);
        top.add(buttons, BorderLayout.SOUTH);

        String[] headers = Arrays.stream(fields).map(Field::label).toArray(String[]::new);
        model = new DefaultTableModel(headers, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        grid = new JTable(model);
        grid.setRowHeight(28);
        grid.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        grid.getSelectionModel().addListSelectionListener(e -> fill());

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(grid), BorderLayout.CENTER);
    }

    private void button(JPanel p, String text, Runnable action) {
        JButton b = new JButton(text);
        b.addActionListener(e -> action.run());
        p.add(b);
    }

    private void error(String message) {
        JOptionPane.showMessageDialog(this, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }

    /** Recharge les listes déroulantes puis le tableau. */
    void refresh() {
        try (Connection c = DB.connect(); Statement s = c.createStatement()) {
            for (int i = 0; i < fields.length; i++) {
                String type = fields[i].type();
                if (!(inputs[i] instanceof JComboBox<?>)) continue;
                @SuppressWarnings("unchecked") JComboBox<Item> box = (JComboBox<Item>) inputs[i];
                box.removeAllItems();
                if (type.startsWith("L:")) {
                    for (String v : type.substring(2).split(",")) box.addItem(new Item(v, v));
                } else {
                    try (ResultSet r = s.executeQuery(type.substring(2))) {
                        while (r.next()) box.addItem(new Item(r.getString(1), r.getString(2)));
                    }
                }
            }
            load();
        } catch (SQLException e) {
            error("Connexion ou lecture impossible : " + e.getMessage());
        }
    }

    private void load() {
        String columns = String.join(",", Arrays.stream(fields).map(Field::column).toList());
        String wanted = search.getText().trim().toLowerCase();
        try (Connection c = DB.connect(); Statement s = c.createStatement();
             ResultSet r = s.executeQuery("SELECT id," + columns + " FROM " + table + " ORDER BY id DESC")) {
            clear();
            rows.clear();
            model.setRowCount(0);
            while (r.next()) {
                String[] raw = new String[fields.length + 1];
                Object[] shown = new Object[fields.length];
                raw[0] = r.getString(1);
                for (int i = 0; i < fields.length; i++) {
                    String v = Objects.toString(r.getString(i + 2), "");
                    if (fields[i].type().equals("H") && v.length() > 16) v = v.substring(0, 16);
                    raw[i + 1] = v;
                    shown[i] = v;
                    if (inputs[i] instanceof JComboBox<?> box)
                        for (int k = 0; k < box.getItemCount(); k++)
                            if (((Item) box.getItemAt(k)).id().equals(v)) shown[i] = box.getItemAt(k).toString();
                }
                if (Arrays.toString(shown).toLowerCase().contains(wanted)) {
                    rows.add(raw);
                    model.addRow(shown);
                }
            }
        } catch (SQLException e) {
            error("Lecture impossible : " + e.getMessage());
        }
    }

    private void fill() {
        int row = grid.getSelectedRow();
        if (row < 0) return;
        String[] raw = rows.get(row);
        selectedId = raw[0];
        for (int i = 0; i < fields.length; i++) {
            if (inputs[i] instanceof JTextField t) t.setText(raw[i + 1]);
            else {
                JComboBox<?> box = (JComboBox<?>) inputs[i];
                for (int k = 0; k < box.getItemCount(); k++)
                    if (((Item) box.getItemAt(k)).id().equals(raw[i + 1])) box.setSelectedIndex(k);
            }
        }
    }

    private void clear() {
        selectedId = null;
        grid.clearSelection();
        for (JComponent in : inputs)
            if (in instanceof JTextField t) t.setText("");
    }

    /** Valide la saisie ; retourne null si un champ est incorrect. */
    private String[] values() {
        String[] v = new String[fields.length];
        for (int i = 0; i < fields.length; i++) {
            String type = fields[i].type();
            if (inputs[i] instanceof JTextField t) v[i] = t.getText().trim();
            else {
                Item item = (Item) ((JComboBox<?>) inputs[i]).getSelectedItem();
                v[i] = item == null ? "" : item.id();
            }
            String problem = null;
            if (v[i].isEmpty()) {
                if (!type.equals("O")) problem = "est obligatoire";
            } else {
                try {
                    if (type.equals("D")) LocalDate.parse(v[i]);
                    if (type.equals("H")) LocalDateTime.parse(v[i].replace(' ', 'T'));
                } catch (java.time.format.DateTimeParseException e) {
                    problem = "a un format de date invalide";
                }
            }
            if (problem != null) {
                error("Le champ « " + fields[i].label() + " » " + problem + ".");
                inputs[i].requestFocusInWindow();
                return null;
            }
        }
        return v;
    }

    private void save(boolean update) {
        if (update && selectedId == null) { error("Sélectionnez d'abord une ligne."); return; }
        String[] v = values();
        if (v == null) return;
        List<String> cols = Arrays.stream(fields).map(Field::column).toList();
        String sql = update
            ? "UPDATE " + table + " SET " + String.join("=?,", cols) + "=? WHERE id=?"
            : "INSERT INTO " + table + "(" + String.join(",", cols) + ") VALUES ("
              + String.join(",", Collections.nCopies(cols.size(), "?")) + ")";
        String[] params = Arrays.copyOf(v, v.length + (update ? 1 : 0));
        if (update) params[v.length] = selectedId;
        execute(sql, params);
    }

    private void delete() {
        if (selectedId == null) { error("Sélectionnez d'abord une ligne."); return; }
        if (JOptionPane.showConfirmDialog(this, "Supprimer cet enregistrement ?", "Confirmation",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION)
            execute("DELETE FROM " + table + " WHERE id=?", selectedId);
    }

    private void execute(String sql, String... params) {
        try (Connection c = DB.connect(); PreparedStatement p = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++)
                p.setString(i + 1, params[i].isEmpty() ? null : params[i]);
            p.executeUpdate();
            load();
        } catch (SQLIntegrityConstraintViolationException e) {
            error("Opération refusée : médecin déjà pris à cette heure, ou enregistrement utilisé ailleurs.");
        } catch (SQLException e) {
            error("Erreur SQL : " + e.getMessage());
        }
    }
}
