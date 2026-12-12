package dev.xdpxi.xdlib.api.v7.config;

import static dev.xdpxi.xdlib.Common.log;

import dev.xdpxi.xdlib.api.v7.gui.Gui;
import dev.xdpxi.xdlib.api.v7.gui.GuiButton;
import dev.xdpxi.xdlib.api.v7.gui.GuiColor;
import dev.xdpxi.xdlib.api.v7.gui.GuiComponent;
import dev.xdpxi.xdlib.api.v7.gui.GuiLabel;
import dev.xdpxi.xdlib.api.v7.gui.GuiScreen;
import dev.xdpxi.xdlib.api.v7.gui.GuiScrollPanel;
import dev.xdpxi.xdlib.api.v7.gui.GuiText;
import dev.xdpxi.xdlib.api.v7.gui.GuiTextField;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

/**
 * Builds a settings screen for the configs of one mod, with the GUI API. A mod menu opens it. The
 * screen has one row per field: a button for a boolean, a text field for a number, a string or a
 * list. A list is typed as values with commas between them.
 *
 * <p>Nothing changes while the player edits. The screen writes the values to the live config
 * object and to the file only when the player presses the save button.
 *
 * <p>Use {@link Hidden} to leave a field out, {@link Range} to limit a number, and {@link Comment}
 * for the tooltip.
 */
public final class ConfigScreen {
  private static final int ROW_HEIGHT = 26;
  private static final int HEADER_HEIGHT = 22;
  private static final int CONTROL_WIDTH = 150;
  private static final int BAR_WIDTH = 6;
  private static final int GAP = 8;
  private static final int COLOR_CHANGED = GuiColor.GOLD;
  private static final int COLOR_NORMAL = GuiColor.WHITE;
  private static final int COLOR_TEXT = 0xFFE0E0E0;

  private ConfigScreen() {}

  /** Whether the mod loaded at least one config that has a field to show. */
  public static boolean hasConfig(String modId) {
    for (ConfigRegistry.Entry entry : ConfigRegistry.configsOf(modId)) {
      if (!editableFields(entry.instance().getClass()).isEmpty()) {
        return true;
      }
    }
    return false;
  }

  /**
   * Creates the screen.
   *
   * @param modId the mod id the configs were loaded for
   * @param title the title at the top of the screen, usually the name of the mod
   * @param nativeParent the native Minecraft screen to show again when the screen closes, or null
   */
  public static GuiScreen create(String modId, String title, Object nativeParent) {
    return new View(modId, title, nativeParent).screen;
  }

  /**
   * Creates the native Minecraft screen that hosts the config screen, without opening it. A mod
   * menu calls this and shows the result. Call it on the client thread.
   */
  public static Object createNative(String modId, String title, Object nativeParent) {
    return Gui.backend().createNativeScreen(create(modId, title, nativeParent));
  }

  // ------------------------------------------------------------------ fields

  private enum Kind {
    BOOLEAN,
    INT,
    LONG,
    FLOAT,
    DOUBLE,
    STRING,
    LIST
  }

  private static Kind kindOf(Field field) {
    Class<?> type = field.getType();
    if (type == boolean.class || type == Boolean.class) return Kind.BOOLEAN;
    if (type == int.class || type == Integer.class) return Kind.INT;
    if (type == long.class || type == Long.class) return Kind.LONG;
    if (type == float.class || type == Float.class) return Kind.FLOAT;
    if (type == double.class || type == Double.class) return Kind.DOUBLE;
    if (type == String.class) return Kind.STRING;
    if (List.class.isAssignableFrom(type)) return Kind.LIST;
    return null;
  }

  private static List<Field> editableFields(Class<?> clazz) {
    List<Field> result = new ArrayList<>();
    for (Field field : ConfigManager.configFields(clazz)) {
      if (Modifier.isFinal(field.getModifiers())) continue;
      if (field.isAnnotationPresent(Hidden.class)) continue;
      if (kindOf(field) != null) result.add(field);
    }
    return result;
  }

  /** The class of the list items, from the generic type of the field. */
  private static Class<?> itemType(Field field) {
    Type generic = field.getGenericType();
    if (generic instanceof ParameterizedType
        && ((ParameterizedType) generic).getActualTypeArguments().length == 1) {
      Type arg = ((ParameterizedType) generic).getActualTypeArguments()[0];
      if (arg instanceof Class<?>) return (Class<?>) arg;
    }
    return String.class;
  }

  /** Turns {@code showFpsCounter} or {@code show_fps} into {@code Show fps counter}. */
  static String humanize(String name) {
    StringBuilder out = new StringBuilder();
    for (int i = 0; i < name.length(); i++) {
      char c = name.charAt(i);
      if (c == '_' || c == '-') {
        if (out.length() > 0 && out.charAt(out.length() - 1) != ' ') out.append(' ');
      } else if (Character.isUpperCase(c) && i > 0 && Character.isLowerCase(name.charAt(i - 1))) {
        out.append(' ').append(Character.toLowerCase(c));
      } else {
        out.append(out.length() == 0 ? Character.toUpperCase(c) : c);
      }
    }
    return out.toString().trim();
  }

  private static String format(Object value) {
    if (value == null) return "";
    if (value instanceof List<?>) {
      List<?> list = (List<?>) value;
      StringBuilder sb = new StringBuilder();
      for (Object item : list) {
        if (sb.length() > 0) sb.append(", ");
        sb.append(item);
      }
      return sb.toString();
    }
    return String.valueOf(value);
  }

  // ------------------------------------------------------------------ editors

  /** Edits one field. Holds a draft value until the player saves. */
  private abstract static class Editor {
    final Field field;
    final Object target;
    final Kind kind;
    final String label;
    GuiLabel labelComponent;
    GuiComponent control;

    Editor(Field field, Object target, Kind kind) {
      this.field = field;
      this.target = target;
      this.kind = kind;
      this.label = humanize(field.getName());
    }

    /** The draft value. Only meaningful when {@link #isValid()}. */
    abstract Object value();

    abstract boolean isValid();

    abstract boolean isChanged();

    /** Puts a value into the widget. */
    abstract void show(Object value);

    abstract void build(GuiText tooltip);

    void refresh() {
      if (labelComponent != null) {
        labelComponent.setColor(isChanged() ? COLOR_CHANGED : COLOR_NORMAL);
      }
    }
  }

  private static final class BooleanEditor extends Editor {
    private boolean draft;
    private final boolean initial;
    private GuiButton button;

    BooleanEditor(Field field, Object target) throws IllegalAccessException {
      super(field, target, Kind.BOOLEAN);
      this.initial = Boolean.TRUE.equals(field.get(target));
      this.draft = initial;
    }

    @Override
    Object value() {
      return draft;
    }

    @Override
    boolean isValid() {
      return true;
    }

    @Override
    boolean isChanged() {
      return draft != initial;
    }

    @Override
    void show(Object value) {
      draft = Boolean.TRUE.equals(value);
      update();
    }

    private void update() {
      if (button != null) {
        button.setText(
            draft
                ? GuiText.literal("On").color(0x55FF55)
                : GuiText.literal("Off").color(0xFF5555));
      }
      refresh();
    }

    @Override
    void build(GuiText tooltip) {
      button =
          Gui.button()
              .size(CONTROL_WIDTH, 20)
              .tooltip(tooltip)
              .onClick(
                  b -> {
                    draft = !draft;
                    update();
                  })
              .build();
      control = button;
      update();
    }
  }

  private static final class TextEditor extends Editor {
    private final String initial;
    private final Range range;
    private final Class<?> itemType;
    private GuiTextField text;

    TextEditor(Field field, Object target, Kind kind) throws IllegalAccessException {
      super(field, target, kind);
      this.initial = format(field.get(target));
      this.range = field.getAnnotation(Range.class);
      this.itemType = kind == Kind.LIST ? itemType(field) : null;
    }

    private String current() {
      return text == null ? initial : text.text();
    }

    @Override
    Object value() {
      return parse(current());
    }

    @Override
    boolean isValid() {
      try {
        parse(current());
        return true;
      } catch (RuntimeException e) {
        return false;
      }
    }

    @Override
    boolean isChanged() {
      return !current().equals(initial);
    }

    @Override
    void show(Object value) {
      if (text != null) text.setText(format(value));
      refresh();
    }

    /** Reads the text. Throws when the text is not a valid value. */
    private Object parse(String raw) {
      String s = raw.trim();
      switch (kind) {
        case INT:
          return checked(Integer.parseInt(s));
        case LONG:
          return checked(Long.parseLong(s));
        case FLOAT:
          return checked(Float.parseFloat(s));
        case DOUBLE:
          return checked(Double.parseDouble(s));
        case LIST:
          return parseList(raw);
        default:
          return raw;
      }
    }

    private Object checked(Number number) {
      double d = number.doubleValue();
      if (Double.isNaN(d) || Double.isInfinite(d)) throw new IllegalArgumentException("not finite");
      if (range != null && (d < range.min() || d > range.max())) {
        throw new IllegalArgumentException("out of range");
      }
      return number;
    }

    private List<Object> parseList(String raw) {
      List<Object> items = new ArrayList<>();
      for (String part : raw.split(",")) {
        String s = part.trim();
        if (s.isEmpty()) continue;
        if (itemType == Integer.class) items.add(Integer.parseInt(s));
        else if (itemType == Long.class) items.add(Long.parseLong(s));
        else if (itemType == Float.class) items.add(Float.parseFloat(s));
        else if (itemType == Double.class) items.add(Double.parseDouble(s));
        else if (itemType == Boolean.class) items.add(Boolean.parseBoolean(s));
        else items.add(s);
      }
      return items;
    }

    @Override
    void build(GuiText tooltip) {
      GuiTextField.Builder b =
          Gui.textField()
              .size(CONTROL_WIDTH, 20)
              .text(initial)
              .maxLength(kind == Kind.LIST ? 2048 : 256)
              .tooltip(tooltip)
              .onChange(
                  value -> {
                    text.setTextColor(isValid() ? COLOR_TEXT : GuiColor.RED);
                    refresh();
                  });
      if (kind == Kind.INT || kind == Kind.LONG) {
        b.filter(s -> s.matches("[-+]?\\d*"));
      } else if (kind == Kind.FLOAT || kind == Kind.DOUBLE) {
        b.filter(s -> s.matches("[-+]?\\d*\\.?\\d*([eE][-+]?\\d*)?"));
      }
      text = b.build();
      control = text;
    }
  }

  // ------------------------------------------------------------------ view

  /** One row: a label and a control, or a header with no control. */
  private static final class Row {
    final GuiLabel label;
    final Editor editor;
    final int y;

    Row(GuiLabel label, Editor editor, int y) {
      this.label = label;
      this.editor = editor;
      this.y = y;
    }
  }

  private static final class View {
    final GuiScreen screen;
    private final List<Editor> editors = new ArrayList<>();
    private final List<Row> rows = new ArrayList<>();
    private final List<Object[]> resets = new ArrayList<>();
    private final GuiLabel titleLabel;
    private final GuiLabel statusLabel;
    private final GuiScrollPanel panel;
    private final GuiButton resetButton;
    private final GuiButton cancelButton;
    private final GuiButton saveButton;
    private final List<ConfigRegistry.Entry> entries;
    private String error = "";

    View(String modId, String title, Object nativeParent) {
      entries = ConfigRegistry.configsOf(modId);
      screen =
          Gui.createScreen().title(GuiText.literal(title)).nativeParent(nativeParent).build();

      titleLabel =
          Gui.label()
              .text(title)
              .color(GuiColor.WHITE)
              .align(GuiLabel.Align.CENTER)
              .size(200, 9)
              .build();
      statusLabel =
          Gui.label()
              .text(() -> GuiText.literal(statusText()))
              .color(GuiColor.RED)
              .align(GuiLabel.Align.CENTER)
              .size(200, 9)
              .build();
      panel = Gui.scrollPanel().size(300, 100).build();

      buildRows();

      resetButton =
          Gui.button()
              .text("Reset all")
              .tooltip("Put every value back to its default. Nothing is saved until you save.")
              .size(100, 20)
              .onClick(b -> resetAll())
              .build();
      cancelButton =
          Gui.button().text("Cancel").size(100, 20).onClick(b -> screen.close()).build();
      saveButton =
          Gui.button().text("Save and close").size(100, 20).onClick(b -> saveAndClose()).build();

      screen.add(titleLabel, panel, statusLabel, resetButton, cancelButton, saveButton);
      screen.onLayout((s, width, height) -> layout(width, height));
      screen.onTick(s -> refresh());
    }

    private void buildRows() {
      int y = 4;
      boolean headers = entries.size() > 1;
      for (ConfigRegistry.Entry entry : entries) {
        ConfigData instance = entry.instance();
        List<Field> fields = editableFields(instance.getClass());
        if (fields.isEmpty()) continue;

        if (headers) {
          GuiLabel header =
              Gui.label().text(humanize(entry.name())).color(COLOR_CHANGED).size(200, 9).build();
          panel.add(header);
          rows.add(new Row(header, null, y));
          y += HEADER_HEIGHT;
        }

        Object defaults = null;
        try {
          defaults = ConfigManager.newDefaults(instance.getClass());
        } catch (IOException e) {
          log.warn("[XDLib] - Config '{}' has no default instance: {}", entry.name(), e.getMessage());
        }

        for (Field field : fields) {
          try {
            Editor editor = createEditor(field, instance);
            Object defaultValue = defaults == null ? null : field.get(defaults);
            editor.build(tooltip(editor, defaultValue));
            editor.labelComponent =
                Gui.label()
                    .text(editor.label)
                    .color(COLOR_NORMAL)
                    .tooltip(tooltip(editor, defaultValue))
                    .size(200, 9)
                    .build();
            panel.add(editor.labelComponent, editor.control);
            rows.add(new Row(editor.labelComponent, editor, y));
            editors.add(editor);
            resets.add(new Object[] {editor, defaultValue, defaults != null});
            y += ROW_HEIGHT;
          } catch (IllegalAccessException | RuntimeException e) {
            log.warn("[XDLib] - Config '{}': cannot edit field '{}'", entry.name(), field.getName());
          }
        }
      }
      panel.setContentHeight(y + 2);
    }

    private static Editor createEditor(Field field, Object target) throws IllegalAccessException {
      Kind kind = kindOf(field);
      return kind == Kind.BOOLEAN
          ? new BooleanEditor(field, target)
          : new TextEditor(field, target, kind);
    }

    private static GuiText tooltip(Editor editor, Object defaultValue) {
      StringBuilder sb = new StringBuilder();
      Comment comment = editor.field.getAnnotation(Comment.class);
      if (comment != null) sb.append(comment.value());
      Range range = editor.field.getAnnotation(Range.class);
      if (range != null && editor.kind != Kind.BOOLEAN && editor.kind != Kind.STRING) {
        if (sb.length() > 0) sb.append('\n');
        boolean hasMin = range.min() > -Double.MAX_VALUE;
        boolean hasMax = range.max() < Double.MAX_VALUE;
        if (hasMin && hasMax) {
          sb.append("From ").append(trim(range.min())).append(" to ").append(trim(range.max()));
        } else if (hasMin) {
          sb.append("At least ").append(trim(range.min()));
        } else if (hasMax) {
          sb.append("At most ").append(trim(range.max()));
        }
      }
      if (defaultValue != null) {
        if (sb.length() > 0) sb.append('\n');
        String shown = format(defaultValue);
        sb.append("Default: ").append(shown.isEmpty() ? "(empty)" : shown);
      }
      return sb.length() == 0 ? null : GuiText.literal(sb.toString());
    }

    private static String trim(double value) {
      return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }

    // -------------------------------------------------------------- layout

    private void layout(int width, int height) {
      titleLabel.setBounds(width / 2 - 100, 14, 200, 9);

      int panelWidth = Math.min(width - 16, 340);
      int panelTop = 34;
      int panelHeight = Math.max(40, height - panelTop - 58);
      panel.setBounds((width - panelWidth) / 2, panelTop, panelWidth, panelHeight);

      int controlX = panelWidth - BAR_WIDTH - GAP / 2 - CONTROL_WIDTH;
      int labelWidth = Math.max(40, controlX - GAP);
      for (Row row : rows) {
        if (row.editor == null) {
          row.label.setBounds(0, row.y + 4, panelWidth - BAR_WIDTH, 9);
        } else {
          row.label.setBounds(0, row.y + 6, labelWidth, 9);
          row.editor.control.setBounds(controlX, row.y, CONTROL_WIDTH, 20);
        }
      }

      int buttonWidth = Math.min(100, (width - 16 - 2 * 4) / 3);
      int left = width / 2 - (3 * buttonWidth + 2 * 4) / 2;
      int buttonY = height - 28;
      resetButton.setBounds(left, buttonY, buttonWidth, 20);
      cancelButton.setBounds(left + buttonWidth + 4, buttonY, buttonWidth, 20);
      saveButton.setBounds(left + 2 * (buttonWidth + 4), buttonY, buttonWidth, 20);
      statusLabel.setBounds(width / 2 - 150, height - 44, 300, 9);
      refresh();
    }

    // -------------------------------------------------------------- state

    private String statusText() {
      if (!error.isEmpty()) return error;
      for (Editor editor : editors) {
        if (!editor.isValid()) return "Fix the value of \"" + editor.label + "\" to save.";
      }
      return "";
    }

    private boolean allValid() {
      for (Editor editor : editors) {
        if (!editor.isValid()) return false;
      }
      return true;
    }

    private void refresh() {
      saveButton.setActive(allValid());
      for (Editor editor : editors) editor.refresh();
    }

    private void resetAll() {
      error = "";
      for (Object[] reset : resets) {
        if ((boolean) reset[2]) ((Editor) reset[0]).show(reset[1]);
      }
      refresh();
    }

    private void saveAndClose() {
      if (!allValid()) return;
      try {
        for (Editor editor : editors) {
          editor.field.set(editor.target, editor.value());
        }
        for (ConfigRegistry.Entry entry : entries) {
          ConfigManager.save(entry.instance(), entry.directory());
        }
      } catch (IllegalAccessException | IOException e) {
        log.error("[XDLib] - Could not save the config screen: {}", e.getMessage());
        error = "Could not save. See the log for the reason.";
        return;
      }
      screen.close();
    }
  }
}
