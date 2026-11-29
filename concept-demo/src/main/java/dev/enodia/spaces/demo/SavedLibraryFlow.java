package dev.enodia.spaces.demo;

import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.icu.text.BreakIterator;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.regex.Pattern;

import dev.enodia.spaces.ui.menu.ConceptPopup;

import static dev.enodia.spaces.demo.ReadingWidgets.LIBRARY_ACCENT;
import static dev.enodia.spaces.demo.ReadingWidgets.LIBRARY_BACKGROUND;
import static dev.enodia.spaces.demo.ReadingWidgets.LIBRARY_SURFACE;
import static dev.enodia.spaces.demo.ReadingWidgets.PRIMARY;
import static dev.enodia.spaces.demo.ReadingWidgets.SECONDARY;

final class SavedLibraryFlow {
    private static final int[] LIST_COLORS = {0xff87c5e8, 0xffa9a0ee, 0xff88c8ab, 0xffe9b482, 0xffe8a5bc, 0xffd7c37e};
    private static final int[] LIST_COLOR_NAMES = {R.string.reading_blue, R.string.reading_purple,
            R.string.reading_green, R.string.reading_orange, R.string.reading_pink, R.string.reading_sand};
    private static final Pattern SAVED_LINK = Pattern.compile("https?://[^\\s<>\"']+", Pattern.CASE_INSENSITIVE);

    private final Context context;
    private final FeedData data;
    private final ReadingSession reading;
    private final SavedSession saved;
    private final ReadingFlow.Host host;
    private final ReadingWidgets widgets;
    private final ReadingPage layout;
    private final Function<String, View> archiveCard;
    private final BiConsumer<FeedData.Post, Integer> openPublication;

    SavedLibraryFlow(Context context, FeedData data, ReadingSession reading, SavedSession saved,
                     ReadingFlow.Host host, ReadingWidgets widgets,
                     Function<String, View> archiveCard,
                     BiConsumer<FeedData.Post, Integer> openPublication) {
        this.context = context;
        this.data = data;
        this.reading = reading;
        this.saved = saved;
        this.host = host;
        this.widgets = widgets;
        this.layout = new ReadingPage(context, reading, host, widgets);
        this.archiveCard = archiveCard;
        this.openPublication = openPublication;
    }

    View view() {
        LinearLayout header = new LinearLayout(context);
        header.setPadding(widgets.dp(14), 0, widgets.dp(12), 0);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setMinimumHeight(widgets.dp(52));
        header.addView(widgets.libraryGlyph(dev.enodia.spaces.ui.R.drawable.dashboard_telegram_mark, 0),
                new LinearLayout.LayoutParams(widgets.dp(24), widgets.dp(24)));
        LinearLayout title = widgets.column();
        title.addView(widgets.text("Telegram", 18, PRIMARY, true));
        title.addView(libraryText(widgets.get(R.string.reading_saved), 11, SECONDARY, 500));
        LinearLayout.LayoutParams titlePosition = new LinearLayout.LayoutParams(0, -2, 1f);
        titlePosition.setMarginStart(widgets.dp(6));
        header.addView(title, titlePosition);
        header.addView(libraryAction(R.drawable.identity_ic_back, R.string.home_back, host::back),
                new LinearLayout.LayoutParams(widgets.dp(42), widgets.dp(42)));
        LinearLayout savedHeader = widgets.column();
        savedHeader.addView(header, new LinearLayout.LayoutParams(-1, widgets.dp(52)));
        View divider = new View(context);
        divider.setBackgroundColor(0x1ae0ebf0);
        savedHeader.addView(divider, new LinearLayout.LayoutParams(-1, widgets.dp(1)));
        View page = layout.start("saved", savedHeader);
        page.setBackgroundColor(LIBRARY_BACKGROUND);

        LinearLayout toolbar = new LinearLayout(context);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout search = new LinearLayout(context);
        search.setGravity(Gravity.CENTER_VERTICAL);
        search.setPadding(widgets.dp(12), 0, widgets.dp(9), 0);
        search.setBackground(widgets.libraryShape(LIBRARY_SURFACE, 23));
        search.addView(widgets.libraryGlyph(R.drawable.space_ui_search, SECONDARY),
                new LinearLayout.LayoutParams(widgets.dp(20), widgets.dp(20)));
        EditText filter = widgets.input(R.string.reading_find_saved, 80);
        filter.setSingleLine(true);
        filter.setText(saved.query);
        filter.setTextSize(14);
        setLibraryTypeface(filter, 500);
        filter.setContentDescription(widgets.get(R.string.reading_find_saved));
        filter.setBackground(null);
        filter.setPadding(widgets.dp(7), widgets.dp(8), widgets.dp(5), widgets.dp(8));
        search.addView(filter, new LinearLayout.LayoutParams(0, -2, 1f));
        toolbar.addView(search, new LinearLayout.LayoutParams(0, widgets.dp(44), 1f));
        String filterName = widgets.get(R.string.reading_material_type, widgets.get(materialLabel(saved.type)));
        View types = libraryAction(R.drawable.space_ui_sliders, filterName, this::chooseMaterialType);
        types.setSelected(saved.type != SavedSession.MaterialType.ALL);
        if (types.isSelected()) {
            types.setBackground(widgets.libraryTouch(0xff23363d, 23));
        }
        LinearLayout.LayoutParams typePosition = new LinearLayout.LayoutParams(widgets.dp(44), widgets.dp(44));
        typePosition.setMarginStart(widgets.dp(7));
        toolbar.addView(types, typePosition);
        boolean tiles = saved.mode == SavedSession.Mode.LISTS;
        View layoutToggle = libraryAction(tiles ? dev.enodia.spaces.ui.R.drawable.dashboard_icon_grid : R.drawable.space_ui_list,
                widgets.get(R.string.reading_saved_view), this::chooseSavedView);
        LinearLayout.LayoutParams toggle = new LinearLayout.LayoutParams(widgets.dp(44), widgets.dp(44));
        toggle.setMarginStart(widgets.dp(7));
        toolbar.addView(layoutToggle, toggle);
        layout.add(toolbar, 9);

        LinearLayout results = widgets.column();
        layout.body().addView(results, new LinearLayout.LayoutParams(-1, -2));
        renderSavedLibrary(results);
        filter.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                saved.query = s.toString();
                renderSavedLibrary(results);
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });

        FrameLayout withAction = new FrameLayout(context);
        withAction.addView(page, new FrameLayout.LayoutParams(-1, -1));
        layout.body().setPadding(widgets.dp(13), widgets.dp(18), widgets.dp(13), widgets.dp(68));
        View addList = libraryAction(dev.enodia.spaces.ui.R.drawable.dashboard_icon_plus,
                R.string.reading_add_list, this::newList);
        addList.setBackground(widgets.libraryTouch(0xff377d91, 24));
        FrameLayout.LayoutParams addPosition = new FrameLayout.LayoutParams(widgets.dp(46), widgets.dp(46),
                Gravity.BOTTOM | Gravity.END);
        addPosition.setMargins(widgets.dp(14), 0, widgets.dp(14), widgets.dp(11));
        withAction.addView(addList, addPosition);
        return withAction;
    }

    private void renderSavedLibrary(LinearLayout results) {
        results.removeAllViews();
        List<SavedMaterial> all = allSavedMaterials();
        if (saved.mode == SavedSession.Mode.LISTS) {
            LinearLayout label = new LinearLayout(context);
            label.setGravity(Gravity.CENTER_VERTICAL);
            TextView mine = libraryText(widgets.get(R.string.reading_my_lists), 16, PRIMARY, 650);
            label.addView(mine, new LinearLayout.LayoutParams(0, widgets.dp(37), 1f));
            mine.setGravity(Gravity.CENTER_VERTICAL);
            if (saved.activeList != null) {
                TextView backToLists = libraryChip(widgets.get(R.string.reading_all), false, () -> openList(null));
                backToLists.setContentDescription(widgets.get(R.string.reading_back_to_lists));
                label.addView(backToLists, new LinearLayout.LayoutParams(-2, widgets.dp(36)));
            }
            results.addView(label, new LinearLayout.LayoutParams(-1, -2));
            List<View> cards = new ArrayList<>();
            for (SavedSession.UserList item : visibleLists()) {
                int count = filteredMaterials(all, item.id, saved.type, saved.query).size();
                cards.add(libraryTile(item.id, item.name, listGlyph(item.icon), item.mark, item.color, count));
            }
            cards.add(libraryTile(null, widgets.get(R.string.reading_new_list_tile),
                    dev.enodia.spaces.ui.R.drawable.dashboard_icon_plus, "", SECONDARY, 0));
            for (int index = 0; index < cards.size(); index += 2) {
                LinearLayout row = new LinearLayout(context);
                row.setBaselineAligned(false);
                row.addView(cards.get(index), new LinearLayout.LayoutParams(0, -2, 1f));
                boolean paired = index + 1 < cards.size();
                LinearLayout.LayoutParams second = new LinearLayout.LayoutParams(0, paired ? -2 : 0, 1f);
                second.setMarginStart(widgets.dp(8));
                row.addView(paired ? cards.get(index + 1) : new View(context), second);
                LinearLayout.LayoutParams rowPosition = new LinearLayout.LayoutParams(-1, -2);
                rowPosition.bottomMargin = widgets.dp(8);
                results.addView(row, rowPosition);
            }
        } else {
            HorizontalScrollView scroll = new HorizontalScrollView(context);
            scroll.setHorizontalScrollBarEnabled(false);
            LinearLayout chips = new LinearLayout(context);
            chips.addView(libraryChip(widgets.get(R.string.reading_all_chip), saved.activeList == null, () -> openList(null)));
            for (SavedSession.UserList item : visibleLists()) {
                chips.addView(libraryChip(item.name, item.id.equals(saved.activeList), () -> openList(item.id)));
            }
            scroll.addView(chips, new HorizontalScrollView.LayoutParams(-2, -2));
            results.addView(scroll, new LinearLayout.LayoutParams(-1, -2));
        }

        LinearLayout label = new LinearLayout(context);
        label.setGravity(Gravity.CENTER_VERTICAL);
        label.setPadding(0, widgets.dp(saved.mode == SavedSession.Mode.LISTS ? 15 : 12), 0, widgets.dp(9));
        List<SavedMaterial> materials = filteredMaterials(all, saved.activeList, saved.type, saved.query);
        String shown = saved.activeList == null ? widgets.get(materialLabel(saved.type)) : listName(saved.activeList);
        SavedSession.UserList active = saved.mode == SavedSession.Mode.LISTS && saved.activeList != null
                ? findList(saved.activeList) : null;
        if (active != null) {
            FrameLayout mark = new FrameLayout(context);
            showListMark(mark, listGlyph(active.icon), active.mark, active.color);
            LinearLayout.LayoutParams markSize = new LinearLayout.LayoutParams(widgets.dp(26), widgets.dp(26));
            markSize.setMarginEnd(widgets.dp(6));
            label.addView(mark, markSize);
        }
        label.addView(libraryText(shown, 14, PRIMARY, 650), new LinearLayout.LayoutParams(0, -2, 1f));
        label.addView(libraryText(materialCount(materials.size()), 10, SECONDARY, 500));
        results.addView(label, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout entries = widgets.column();
        results.addView(entries, new LinearLayout.LayoutParams(-1, -2));
        savedResults(entries, materials);
    }

    private View libraryTile(String id, String title, int glyph, String emoji, int color, int count) {
        boolean selected = id != null && id.equals(saved.activeList);
        FrameLayout cell = new FrameLayout(context);
        cell.setSelected(selected);
        cell.setBackground(widgets.libraryTouch(blend(LIBRARY_SURFACE, color, selected ? .16f : .07f), 18));
        cell.setContentDescription(id == null ? widgets.get(R.string.reading_add_list) : title);
        cell.setOnClickListener(view -> {
            if (id == null) {
                newList();
            } else {
                openList(id);
            }
        });
        cell.setFocusable(true);
        LinearLayout content = widgets.column();
        content.setPadding(widgets.dp(11), widgets.dp(12), widgets.dp(11), widgets.dp(11));
        content.setMinimumHeight(widgets.dp(108));
        FrameLayout mark = new FrameLayout(context);
        showListMark(mark, glyph, emoji, color);
        content.addView(mark, new LinearLayout.LayoutParams(widgets.dp(34), widgets.dp(34)));
        TextView name = libraryText(title, 13, PRIMARY, 650);
        name.setMaxLines(2);
        LinearLayout.LayoutParams caption = new LinearLayout.LayoutParams(-1, -2);
        caption.topMargin = widgets.dp(9);
        content.addView(name, caption);
        if (id != null) {
            TextView countLabel = libraryText(materialCount(count), 10, SECONDARY, 500);
            LinearLayout.LayoutParams countSize = new LinearLayout.LayoutParams(-1, -2);
            countSize.topMargin = widgets.dp(3);
            content.addView(countLabel, countSize);
        }
        content.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        cell.addView(content, new FrameLayout.LayoutParams(-1, -2));
        if (id != null) {
            ImageView edit = libraryAction(R.drawable.space_ui_more, widgets.get(R.string.reading_edit_named_list, title),
                    () -> editList(findList(id)));
            edit.setBackground(widgets.libraryTouch(Color.TRANSPARENT, 20));
            FrameLayout.LayoutParams editPosition = new FrameLayout.LayoutParams(widgets.dp(44), widgets.dp(44), Gravity.TOP | Gravity.END);
            editPosition.setMarginEnd(widgets.dp(2));
            editPosition.topMargin = widgets.dp(3);
            cell.addView(edit, editPosition);
        }
        if (selected) {
            ImageView check = widgets.libraryGlyph(R.drawable.identity_ic_check, color);
            FrameLayout.LayoutParams badge = new FrameLayout.LayoutParams(widgets.dp(17), widgets.dp(17), Gravity.TOP | Gravity.END);
            badge.topMargin = widgets.dp(11);
            badge.setMarginEnd(widgets.dp(42));
            cell.addView(check, badge);
        }
        return cell;
    }

    private static final class SavedMaterial {
        final SavedSession.MaterialType type;
        final String title;
        final String summary;
        final List<String> lists;
        final List<String> photos;
        final Runnable open;
        final SavedSession.Item savedItem;
        final FeedData.SavedChecklist checklist;
        final String updated;
        final String archivePostId;

        SavedMaterial(SavedSession.MaterialType type, String title, String summary, List<String> lists,
                      List<String> photos, Runnable open, SavedSession.Item savedItem,
                      FeedData.SavedChecklist checklist, String updated, String archivePostId) {
            this.type = type;
            this.title = title;
            this.summary = summary;
            this.lists = lists;
            this.photos = photos;
            this.open = open;
            this.savedItem = savedItem;
            this.checklist = checklist;
            this.updated = updated;
            this.archivePostId = archivePostId;
        }

        boolean matches(SavedSession.MaterialType filter, String query, String list) {
            if ((list != null && !lists.contains(list))
                    || !(title + " " + summary).toLowerCase(Locale.ROOT).contains(query)) {
                return false;
            }
            if (type == SavedSession.MaterialType.ARCHIVE) {
                return filter == type;
            }
            switch (filter) {
                case ALL: return true;
                case MEDIA: return !photos.isEmpty();
                case LINKS: return (type == SavedSession.MaterialType.NOTES || type == SavedSession.MaterialType.POSTS)
                        && SAVED_LINK.matcher(summary).find();
                default: return filter == type;
            }
        }
    }

    private void addSavedChecklist(List<SavedMaterial> materials, FeedData.SavedChecklist checklist) {
        List<String> lines = new ArrayList<>();
        for (FeedData.SavedChecklist.Item item : checklist.items) {
            lines.add(item.text);
        }
        List<String> lists = checklist.listId.isEmpty()
                ? Collections.emptyList() : Collections.singletonList(checklist.listId);
        materials.add(new SavedMaterial(SavedSession.MaterialType.CHECKLISTS, checklist.title,
                String.join("\n", lines), lists, Collections.emptyList(), null, null, checklist, "", ""));
    }

    private List<SavedMaterial> allSavedMaterials() {
        List<SavedMaterial> materials = new ArrayList<>();
        for (SavedSession.Item item : saved.items(null)) {
            FeedData.Post post = item.reference.source == SavedSession.Source.POST ? data.post(item.reference.itemId) : null;
            SavedSession.MaterialType type = item.reference.source == SavedSession.Source.POST
                    ? SavedSession.MaterialType.POSTS : SavedSession.MaterialType.NOTES;
            List<String> photos = post == null ? Collections.emptyList() : savedPhotos(post);
            materials.add(new SavedMaterial(type, item.title, item.body, new ArrayList<>(item.lists()), photos,
                    () -> openSaved(item), item, null, "", ""));
        }
        for (FeedData.Note note : data.notes) {
            materials.add(new SavedMaterial(SavedSession.MaterialType.NOTES, note.title, note.text,
                    Collections.singletonList(note.listId), Collections.emptyList(),
                    () -> showSavedText(note.title, note.text), null, null, note.updated, ""));
        }
        for (FeedData.SavedChecklist checklist : saved.checklists()) {
            addSavedChecklist(materials, checklist);
        }
        for (FeedData.SavedChecklist checklist : data.savedChecklists) {
            addSavedChecklist(materials, checklist);
        }
        for (FeedData.Post post : data.wall) {
            if (!host.isOwnPublication(post) || saved.contains(postReference(post.id))
                    || !host.canShowPublication(post)) {
                continue;
            }
            SavedSession.MaterialType type = "personal".equals(post.context)
                    ? SavedSession.MaterialType.MEDIA : SavedSession.MaterialType.ARCHIVE;
            if (type == SavedSession.MaterialType.ARCHIVE || !post.photos.isEmpty()) {
                materials.add(new SavedMaterial(type, post.title, post.fullText,
                        Collections.emptyList(), post.photos, () -> host.open("post:" + post.id), null, null, "",
                        type == SavedSession.MaterialType.ARCHIVE ? post.id : ""));
            }
        }
        addSavedFile(materials, R.string.reading_demo_brief, "project-brief");
        addSavedFile(materials, R.string.reading_demo_travel_file, "travel-checklist");
        return materials;
    }

    private List<String> savedPhotos(FeedData.Post post) {
        if (!post.photos.isEmpty()) {
            return post.photos;
        }
        for (FeedData.Post wallPost : data.wall) {
            if (wallPost.id.equals(post.id)) {
                return wallPost.photos;
            }
        }
        return Collections.emptyList();
    }

    private void addSavedFile(List<SavedMaterial> materials, int label, String file) {
        String title = widgets.get(label);
        String detail = widgets.get(R.string.reading_demo_text_file);
        materials.add(new SavedMaterial(SavedSession.MaterialType.FILES, title, detail,
                Collections.emptyList(), Collections.emptyList(),
                () -> previewSavedFile(title, file), null, null, "", ""));
    }

    private void previewSavedFile(String title, String file) {
        String extension = "en".equals(widgets.locale().getLanguage()) ? ".en.txt" : ".txt";
        try (InputStream input = context.getAssets().open("saved/" + file + extension);
             ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[1024];
            int count;
            while ((count = input.read(buffer)) != -1) {
                bytes.write(buffer, 0, count);
            }
            showSavedText(title, new String(bytes.toByteArray(), StandardCharsets.UTF_8));
        } catch (IOException unavailable) {
            showSavedText(title, widgets.get(R.string.reading_demo_unavailable_file));
        }
    }

    private void showSavedText(String title, String content) {
        showSavedText(title, content, null);
    }

    private void showSavedText(String title, String content, Runnable openSource) {
        AlertDialog.Builder preview = new AlertDialog.Builder(context).setTitle(title).setMessage(content)
                .setPositiveButton(R.string.close, null);
        if (openSource != null) {
            preview.setNeutralButton(R.string.live_fragment_source, (dialog, which) -> openSource.run());
        }
        preview.show();
    }

    void showLiveFragment(SavedSession.Item note) {
        FeedData.Post post = data.post(note.reference.containerId);
        Runnable openSource = post == null || !host.canShowPublication(post) ? null
                : () -> openPublication.accept(post, Integer.parseInt(note.reference.itemId));
        showSavedText(note.title, note.body, openSource);
    }

    private List<SavedMaterial> filteredMaterials(List<SavedMaterial> materials, String list,
                                                  SavedSession.MaterialType type, String search) {
        List<SavedMaterial> matches = new ArrayList<>();
        String query = search.trim().toLowerCase(Locale.ROOT);
        for (SavedMaterial material : materials) {
            if (material.matches(type, query, list)) {
                matches.add(material);
            }
        }
        return matches;
    }

    private void chooseMaterialType(View anchor) {
        List<SavedMaterial> all = allSavedMaterials();
        SavedSession.MaterialType[] types = SavedSession.MaterialType.values();
        String[] labels = new String[types.length];
        String[] counts = new String[types.length];
        int[] icons = {R.drawable.space_ui_layers, R.drawable.space_ui_note, R.drawable.space_ui_check,
                R.drawable.space_ui_broadcast, R.drawable.identity_ic_image, R.drawable.space_ui_file,
                R.drawable.space_ui_share, R.drawable.space_ui_folder};
        for (int index = 0; index < types.length; index++) {
            labels[index] = widgets.get(materialLabel(types[index]));
            counts[index] = materialCount(filteredMaterials(all, null, types[index], "").size());
        }
        ConceptPopup.choose(context, anchor, widgets.get(R.string.reading_filter_material), labels, icons, counts,
                saved.type.ordinal(), index -> {
                    saved.type = types[index];
                    reading.offset("saved", 0);
                    host.render();
                });
    }

    private void chooseSavedView(View anchor) {
        ConceptPopup.choose(context, anchor, widgets.get(R.string.reading_saved_view),
                new String[] {widgets.get(R.string.reading_saved_flat), widgets.get(R.string.reading_saved_grouped)},
                new int[] {R.drawable.space_ui_list, dev.enodia.spaces.ui.R.drawable.dashboard_icon_grid},
                null, saved.mode == SavedSession.Mode.LISTS ? 1 : 0,
                index -> mode(index == 0 ? SavedSession.Mode.ALL : SavedSession.Mode.LISTS));
    }

    private int materialLabel(SavedSession.MaterialType type) {
        switch (type) {
            case NOTES: return R.string.reading_material_notes;
            case CHECKLISTS: return R.string.reading_material_checklists;
            case POSTS: return R.string.reading_material_posts;
            case MEDIA: return R.string.reading_material_media;
            case FILES: return R.string.reading_material_files;
            case LINKS: return R.string.reading_material_links;
            case ARCHIVE: return R.string.reading_material_archive;
            default: return R.string.reading_all;
        }
    }

    private String materialCount(int count) {
        return context.getResources().getQuantityString(R.plurals.reading_material_count, count, count);
    }

    private TextView libraryText(String label, int size, int color, int weight) {
        TextView view = widgets.text(label, size, color, false);
        setLibraryTypeface(view, weight);
        return view;
    }

    private void setLibraryTypeface(TextView view, int weight) {
        view.setTypeface(context.getResources().getFont(R.font.manrope));
        view.setFontVariationSettings("'wght' " + weight);
        view.setIncludeFontPadding(false);
    }

    private TextView libraryChip(String label, boolean selected, Runnable action) {
        TextView chip = libraryText(label, 12, selected ? LIBRARY_ACCENT : SECONDARY, selected ? 650 : 500);
        chip.setGravity(Gravity.CENTER);
        chip.setMinHeight(widgets.dp(36));
        chip.setPadding(widgets.dp(11), widgets.dp(4), widgets.dp(11), widgets.dp(4));
        chip.setBackground(widgets.libraryTouch(selected ? 0xff23363d : LIBRARY_SURFACE, 20));
        chip.setSelected(selected);
        chip.setOnClickListener(view -> action.run());
        chip.setFocusable(true);
        LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(-2, -2);
        position.setMarginEnd(widgets.dp(5));
        chip.setLayoutParams(position);
        return chip;
    }

    private ImageView libraryAction(int glyph, int caption, Runnable action) {
        return libraryAction(glyph, widgets.get(caption), action);
    }

    private ImageView libraryAction(int glyph, String caption, Runnable action) {
        return libraryAction(glyph, caption, view -> action.run());
    }

    private ImageView libraryAction(int glyph, String caption, View.OnClickListener action) {
        ImageView icon = widgets.libraryGlyph(glyph, PRIMARY);
        icon.setPadding(widgets.dp(10), widgets.dp(10), widgets.dp(10), widgets.dp(10));
        icon.setContentDescription(caption);
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        icon.setFocusable(true);
        icon.setOnClickListener(action);
        icon.setBackground(widgets.libraryTouch(LIBRARY_SURFACE, 23));
        return icon;
    }

    private static int blend(int base, int tint, float strength) {
        float rest = 1f - strength;
        return Color.rgb(Math.round(Color.red(base) * rest + Color.red(tint) * strength),
                Math.round(Color.green(base) * rest + Color.green(tint) * strength),
                Math.round(Color.blue(base) * rest + Color.blue(tint) * strength));
    }

    private void savedResults(LinearLayout results, List<SavedMaterial> materials) {
        for (SavedMaterial material : materials) {
            View card;
            if (material.checklist != null) {
                card = savedChecklist(material);
            } else if (!material.archivePostId.isEmpty()) {
                card = archiveCard.apply(material.archivePostId);
                if (card == null) {
                    continue;
                }
            } else if ((saved.type == SavedSession.MaterialType.MEDIA || material.type == SavedSession.MaterialType.MEDIA)
                    && !material.photos.isEmpty()) {
                card = savedMedia(material);
            } else {
                card = savedEntry(material);
            }
            LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(-1, -2);
            position.bottomMargin = widgets.dp(9);
            results.addView(card, position);
        }
        if (materials.isEmpty()) {
            results.addView(savedEmpty());
        }
    }

    private View savedEmpty() {
        boolean searching = !saved.query.trim().isEmpty();
        LinearLayout empty = widgets.column();
        empty.setPadding(widgets.dp(20), widgets.dp(25), widgets.dp(20), widgets.dp(25));
        empty.setGravity(Gravity.CENTER_HORIZONTAL);
        empty.addView(widgets.libraryGlyph(searching ? R.drawable.space_ui_search : R.drawable.identity_ic_bookmark,
                LIBRARY_ACCENT), new LinearLayout.LayoutParams(widgets.dp(27), widgets.dp(27)));
        TextView title = libraryText(widgets.get(searching ? R.string.reading_search_empty : R.string.reading_empty_saved),
                14, PRIMARY, 650);
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams heading = new LinearLayout.LayoutParams(-1, -2);
        heading.topMargin = widgets.dp(9);
        empty.addView(title, heading);
        TextView detail = libraryText(widgets.get(searching ? R.string.reading_saved_search_hint : R.string.reading_saved_empty_hint),
                11, SECONDARY, 500);
        detail.setGravity(Gravity.CENTER);
        detail.setMaxWidth(widgets.dp(250));
        LinearLayout.LayoutParams description = new LinearLayout.LayoutParams(-2, -2);
        description.topMargin = widgets.dp(6);
        empty.addView(detail, description);
        if (saved.activeList != null || saved.type != SavedSession.MaterialType.ALL) {
            empty.addView(savedTextAction(widgets.get(R.string.reading_reset_filters), () -> {
                saved.activeList = null;
                saved.type = SavedSession.MaterialType.ALL;
                reading.offset("saved", 0);
                host.render();
            }));
        }
        return empty;
    }

    private void savedItemActions(SavedSession.Item item) {
        new AlertDialog.Builder(context).setTitle(item.title)
                .setItems(new String[] {widgets.get(R.string.reading_choose_list), widgets.get(R.string.reading_remove_saved)},
                        (dialog, option) -> {
                            if (option == 0) {
                                manageSavedLists(item);
                            } else {
                                saved.remove(item.reference);
                                host.render();
                            }
                        }).show();
    }

    private LinearLayout savedPanel() {
        LinearLayout panel = widgets.column();
        panel.setPadding(widgets.dp(11), widgets.dp(12), widgets.dp(11), widgets.dp(11));
        panel.setBackground(widgets.libraryShape(LIBRARY_SURFACE, 15));
        return panel;
    }

    private void savedHeading(LinearLayout panel, String title, String type, int glyph) {
        LinearLayout eyebrow = new LinearLayout(context);
        eyebrow.setGravity(Gravity.CENTER_VERTICAL);
        eyebrow.addView(widgets.libraryGlyph(glyph, SECONDARY), new LinearLayout.LayoutParams(widgets.dp(11), widgets.dp(11)));
        TextView name = libraryText(type, 9, SECONDARY, 550);
        LinearLayout.LayoutParams label = new LinearLayout.LayoutParams(-2, -2);
        label.setMarginStart(widgets.dp(4));
        eyebrow.addView(name, label);
        panel.addView(eyebrow, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams titlePosition = new LinearLayout.LayoutParams(-1, -2);
        titlePosition.topMargin = widgets.dp(6);
        panel.addView(libraryText(title, 14, PRIMARY, 650), titlePosition);
    }

    private View savedChecklist(SavedMaterial material) {
        FeedData.SavedChecklist checklist = material.checklist;
        LinearLayout panel = savedPanel();
        savedHeading(panel, checklist.title, widgets.get(R.string.compose_checklist), R.drawable.identity_ic_check);
        ProgressBar bar = new ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(Math.max(1, checklist.items.size()));
        bar.setProgress(completedItems(checklist));
        bar.setProgressTintList(ColorStateList.valueOf(LIBRARY_ACCENT));
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(0x1ae0ebf0));
        bar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams barPosition = new LinearLayout.LayoutParams(-1, widgets.dp(3));
        barPosition.topMargin = widgets.dp(11);
        panel.addView(bar, barPosition);
        TextView progress = libraryText(checklistProgress(checklist), 10, SECONDARY, 500);
        LinearLayout.LayoutParams progressPosition = new LinearLayout.LayoutParams(-1, -2);
        progressPosition.topMargin = widgets.dp(5);
        panel.addView(progress, progressPosition);
        for (int index = 0; index < checklist.items.size(); index++) {
            int row = index;
            CheckBox item = new CheckBox(context);
            item.setText(checklist.items.get(index).text);
            item.setButtonTintList(new ColorStateList(
                    new int[][] { {android.R.attr.state_checked}, {} }, new int[] {LIBRARY_ACCENT, SECONDARY}));
            item.setTextSize(12);
            setLibraryTypeface(item, 500);
            item.setMinHeight(widgets.dp(36));
            item.setChecked(saved.checklistDone(checklist, index));
            styleSavedCheck(item, item.isChecked());
            item.setOnCheckedChangeListener((view, checked) -> {
                saved.updateChecklist(checklist, row, checked);
                styleSavedCheck(item, checked);
                bar.setProgress(completedItems(checklist));
                progress.setText(checklistProgress(checklist));
            });
            panel.addView(item, new LinearLayout.LayoutParams(-1, -2));
        }
        addSavedMemberships(panel, material);
        return panel;
    }

    private static void styleSavedCheck(CheckBox item, boolean checked) {
        item.setTextColor(checked ? SECONDARY : PRIMARY);
        item.setPaintFlags(checked ? item.getPaintFlags() | android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
                : item.getPaintFlags() & ~android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);
    }

    private String checklistProgress(FeedData.SavedChecklist checklist) {
        return widgets.get(R.string.reading_checklist_progress, completedItems(checklist), checklist.items.size());
    }

    private int completedItems(FeedData.SavedChecklist checklist) {
        int checked = 0;
        for (int index = 0; index < checklist.items.size(); index++) {
            if (saved.checklistDone(checklist, index)) {
                checked++;
            }
        }
        return checked;
    }

    private View savedMedia(SavedMaterial material) {
        LinearLayout panel = savedPanel();
        savedHeading(panel, material.title, widgets.get(R.string.reading_material_media), R.drawable.identity_ic_image);
        HorizontalScrollView scroller = new HorizontalScrollView(context);
        scroller.setHorizontalScrollBarEnabled(false);
        LinearLayout strip = new LinearLayout(context);
        for (String key : material.photos) {
            Drawable photo = widgets.drawable(key);
            if (photo != null) {
                ImageView thumb = new ImageView(context);
                thumb.setImageDrawable(photo);
                thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
                thumb.setBackground(widgets.libraryShape(LIBRARY_BACKGROUND, 8));
                thumb.setClipToOutline(true);
                thumb.setContentDescription(material.title);
                thumb.setOnClickListener(view -> host.showPhoto(material.title, key));
                thumb.setFocusable(true);
                LinearLayout.LayoutParams tile = new LinearLayout.LayoutParams(widgets.dp(94), widgets.dp(94));
                tile.setMarginEnd(widgets.dp(6));
                strip.addView(thumb, tile);
            }
        }
        scroller.addView(strip);
        LinearLayout.LayoutParams stripPosition = new LinearLayout.LayoutParams(-1, -2);
        stripPosition.topMargin = widgets.dp(9);
        panel.addView(scroller, stripPosition);
        TextView source = savedTextAction(widgets.get(R.string.reading_open_material), material.open);
        if (material.savedItem != null) {
            source.setOnLongClickListener(view -> {
                savedItemActions(material.savedItem);
                return true;
            });
        }
        panel.addView(source, new LinearLayout.LayoutParams(-2, -2));
        addSavedMemberships(panel, material);
        return panel;
    }

    private View savedEntry(SavedMaterial material) {
        LinearLayout panel = savedPanel();
        LinearLayout open = widgets.column();
        int glyph = material.type == SavedSession.MaterialType.FILES ? R.drawable.space_ui_file : R.drawable.space_ui_note;
        String type = material.type == SavedSession.MaterialType.NOTES
                ? widgets.get(R.string.reading_saved_note) : widgets.get(materialLabel(material.type));
        savedHeading(open, material.title, type, glyph);
        if (!material.summary.isEmpty()) {
            TextView excerpt = libraryText(material.summary, 12, SECONDARY, 500);
            excerpt.setLineSpacing(widgets.dp(2), 1f);
            excerpt.setMaxLines(4);
            excerpt.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams excerptPosition = new LinearLayout.LayoutParams(-1, -2);
            excerptPosition.topMargin = widgets.dp(8);
            open.addView(excerpt, excerptPosition);
        }
        open.setContentDescription(material.summary.isEmpty() ? material.title : material.title + "\n" + material.summary);
        open.setBackground(widgets.libraryTouch(Color.TRANSPARENT, 11));
        open.setFocusable(true);
        open.setOnClickListener(view -> material.open.run());
        if (material.savedItem != null) {
            open.setOnLongClickListener(view -> {
                savedItemActions(material.savedItem);
                return true;
            });
        }
        panel.addView(open, new LinearLayout.LayoutParams(-1, -2));
        addSavedMemberships(panel, material);
        if (!material.updated.isEmpty()) {
            LinearLayout.LayoutParams datePosition = new LinearLayout.LayoutParams(-1, -2);
            datePosition.topMargin = widgets.dp(5);
            panel.addView(libraryText(material.updated, 9, 0xff7e898f, 500), datePosition);
        }
        return panel;
    }

    private void addSavedMemberships(LinearLayout panel, SavedMaterial material) {
        if (material.lists.isEmpty()) {
            return;
        }
        LinearLayout tags = new LinearLayout(context);
        for (String id : material.lists) {
            SavedSession.UserList list = findList(id);
            if (list != null) {
                TextView tag = savedTextAction(list.name, () -> openList(id));
                LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(-2, -2);
                position.setMarginEnd(widgets.dp(11));
                tags.addView(tag, position);
            }
        }
        if (tags.getChildCount() != 0) {
            HorizontalScrollView strip = new HorizontalScrollView(context);
            strip.setHorizontalScrollBarEnabled(false);
            strip.addView(tags, new HorizontalScrollView.LayoutParams(-2, -2));
            panel.addView(strip, new LinearLayout.LayoutParams(-1, -2));
        }
    }

    private TextView savedTextAction(String label, Runnable action) {
        TextView text = libraryText(label, 11, LIBRARY_ACCENT, 600);
        text.setGravity(Gravity.CENTER_VERTICAL);
        text.setMinimumHeight(widgets.dp(30));
        text.setFocusable(true);
        text.setOnClickListener(view -> action.run());
        return text;
    }

    void save(View anchor, SavedSession.Reference reference, String title, String body) {
        List<SavedSession.UserList> lists = visibleLists();
        String[] names = new String[lists.size() + 2];
        int create = names.length - 1;
        names[0] = widgets.get(R.string.reading_destination_no_list);
        for (int index = 0; index < lists.size(); index++) {
            names[index + 1] = lists.get(index).name;
        }
        names[create] = widgets.get(R.string.reading_new_list_tile);
        ConceptPopup.chooseWithArtwork(context, anchor, widgets.get(R.string.reading_destination_title), names, null,
                index -> destinationArtwork(index, create, lists), -1, option -> {
                    if (option == create) {
                        editList(null, list -> saveToDestination(reference, title, body, list.id));
                    } else if (option == 0) {
                        saveToDestination(reference, title, body, null);
                    } else {
                        saveToDestination(reference, title, body, lists.get(option - 1).id);
                    }
                });
    }

    private View destinationArtwork(int index, int create, List<SavedSession.UserList> lists) {
        if (index == 0) {
            return widgets.libraryGlyph(R.drawable.identity_ic_bookmark, LIBRARY_ACCENT);
        }
        if (index == create) {
            return widgets.libraryGlyph(dev.enodia.spaces.ui.R.drawable.dashboard_icon_plus, LIBRARY_ACCENT);
        }
        SavedSession.UserList list = lists.get(index - 1);
        FrameLayout mark = new FrameLayout(context);
        showListMark(mark, listGlyph(list.icon), list.mark, list.color);
        return mark;
    }

    private void saveToDestination(SavedSession.Reference reference, String title, String body, String listId) {
        if (listId != null && findList(listId) == null) {
            return;
        }
        boolean existing = saved.contains(reference);
        saved.save(reference, title, body);
        if (listId != null) {
            saved.assign(reference, listId, true);
        }
        int confirmation = existing && listId == null ? R.string.reading_destination_already_saved
                : R.string.reading_destination_saved;
        android.widget.Toast.makeText(context, widgets.get(confirmation), android.widget.Toast.LENGTH_SHORT).show();
        host.render();
    }

    private void manageSavedLists(SavedSession.Item item) {
        List<String> ids = new ArrayList<>();
        List<String> titles = new ArrayList<>();
        for (SavedSession.UserList list : visibleLists()) {
            ids.add(list.id);
            titles.add(list.name);
        }
        boolean[] selected = new boolean[ids.size()];
        for (int index = 0; index < ids.size(); index++) {
            selected[index] = item.lists().contains(ids.get(index));
        }
        AlertDialog dialog = new AlertDialog.Builder(context).setTitle(R.string.reading_saved)
                .setMultiChoiceItems(titles.toArray(new String[0]), selected,
                        (selection, index, checked) -> selected[index] = checked)
                .setPositiveButton(R.string.reading_done, (selection, which) -> {
                    for (int index = 0; index < selected.length; index++) {
                        saved.assign(item.reference, ids.get(index), selected[index]);
                    }
                }).create();
        dialog.setOnDismissListener(ignored -> host.render());
        dialog.show();
    }

    private void openSaved(SavedSession.Item savedItem) {
        SavedSession.Reference item = savedItem.reference;
        if (item.source == SavedSession.Source.CHAT) {
            host.openMessage(item.containerId, item.itemId);
        } else if (item.source == SavedSession.Source.POST) {
            host.open("post:" + item.itemId);
        } else if (item.source == SavedSession.Source.NOTE) {
            showLiveFragment(savedItem);
        }
    }

    private void mode(SavedSession.Mode mode) {
        saved.mode = mode;
        saved.activeList = null;
        saved.query = "";
        host.render();
    }

    private void openList(String id) {
        saved.activeList = id;
        host.render();
    }

    private List<SavedSession.UserList> visibleLists() {
        List<SavedSession.UserList> lists = new ArrayList<>();
        for (FeedData.Collection item : data.collections) {
            int color = LIST_COLORS[0];
            SavedSession.ListIcon icon = SavedSession.ListIcon.FOLDER;
            switch (item.id) {
                case "travel": icon = SavedSession.ListIcon.COMPASS; break;
                case "books": icon = SavedSession.ListIcon.BOOK; color = LIST_COLORS[1]; break;
                case "ideas": icon = SavedSession.ListIcon.IDEA; color = LIST_COLORS[3]; break;
                default: break;
            }
            lists.add(saved.listAppearance(new SavedSession.UserList(item.id, item.name, "", icon, color)));
        }
        lists.addAll(saved.createdLists());
        return lists;
    }

    private SavedSession.UserList findList(String id) {
        for (SavedSession.UserList item : visibleLists()) {
            if (id.equals(item.id)) {
                return item;
            }
        }
        return null;
    }

    private String listName(String id) {
        SavedSession.UserList item = findList(id);
        return item == null ? widgets.get(R.string.reading_lists) : item.name;
    }

    private int listGlyph(SavedSession.ListIcon icon) {
        switch (icon) {
            case BOOK: return R.drawable.reading_saved_book;
            case COMPASS: return R.drawable.reading_saved_compass;
            case IDEA: return R.drawable.reading_saved_bolt;
            case HEART: return R.drawable.reading_saved_heart;
            case WORK: return dev.enodia.spaces.ui.R.drawable.dashboard_icon_briefcase;
            default: return R.drawable.space_ui_folder;
        }
    }

    private int listIconLabel(SavedSession.ListIcon icon) {
        switch (icon) {
            case BOOK: return R.string.reading_list_book;
            case COMPASS: return R.string.reading_list_compass;
            case IDEA: return R.string.reading_list_idea;
            case HEART: return R.string.reading_list_heart;
            case WORK: return R.string.reading_list_work;
            default: return R.string.reading_list_folder;
        }
    }

    private void showListMark(FrameLayout mark, int glyph, String emoji, int color) {
        mark.removeAllViews();
        mark.setBackground(widgets.libraryShape(blend(LIBRARY_SURFACE, color, .22f), 12));
        if (emoji.isEmpty()) {
            mark.addView(widgets.libraryGlyph(glyph, color), new FrameLayout.LayoutParams(widgets.dp(20), widgets.dp(20), Gravity.CENTER));
        } else {
            TextView custom = widgets.text(emoji, 19, color, true);
            custom.setGravity(Gravity.CENTER);
            mark.addView(custom, new FrameLayout.LayoutParams(-1, -1));
        }
    }

    private String firstGrapheme(String value) {
        String trimmed = value.trim();
        BreakIterator iterator = BreakIterator.getCharacterInstance(widgets.locale());
        iterator.setText(trimmed);
        int end = iterator.next();
        return end == BreakIterator.DONE ? "" : trimmed.substring(0, end);
    }

    private void newList() {
        editList(null);
    }

    private void editList(SavedSession.UserList current) {
        editList(current, null);
    }

    private void editList(SavedSession.UserList current, Consumer<SavedSession.UserList> saveDestination) {
        LinearLayout fields = widgets.column();
        fields.setPadding(widgets.dp(22), widgets.dp(6), widgets.dp(22), widgets.dp(10));
        FrameLayout preview = new FrameLayout(context);
        preview.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout header = new LinearLayout(context);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(preview, new LinearLayout.LayoutParams(widgets.dp(40), widgets.dp(40)));
        EditText title = widgets.input(R.string.reading_list_name, saveDestination == null ? 60 : 80);
        title.setSingleLine(true);
        title.setText(current == null ? "" : current.name);
        title.setContentDescription(widgets.get(R.string.reading_list_name));
        LinearLayout.LayoutParams titlePosition = new LinearLayout.LayoutParams(0, -2, 1);
        titlePosition.setMarginStart(widgets.dp(10));
        header.addView(title, titlePosition);
        fields.addView(header, new LinearLayout.LayoutParams(-1, -2));

        EditText emoji = widgets.input(R.string.reading_list_icon, 16);
        emoji.setSingleLine(true);
        emoji.setText(current == null ? "" : current.mark);
        emoji.setContentDescription(widgets.get(R.string.reading_list_icon));

        LinearLayout colors = new LinearLayout(context);
        LinearLayout icons = new LinearLayout(context);
        int[] color = {current == null ? LIST_COLORS[0] : current.color};
        SavedSession.ListIcon[] icon = {current == null ? SavedSession.ListIcon.FOLDER : current.icon};
        SavedSession.ListIcon[] options = SavedSession.ListIcon.values();
        Runnable refresh = () -> {
            String mark = firstGrapheme(emoji.getText().toString());
            showListMark(preview, listGlyph(icon[0]), mark, color[0]);
            for (int index = 0; index < colors.getChildCount(); index++) {
                Button option = (Button) colors.getChildAt(index);
                boolean checked = LIST_COLORS[index] == color[0];
                option.setSelected(checked);
                option.setText(checked ? "✓" : "●");
            }
            for (int index = 0; index < icons.getChildCount(); index++) {
                View option = icons.getChildAt(index);
                boolean checked = mark.isEmpty() && options[index] == icon[0];
                option.setSelected(checked);
                option.setBackground(widgets.libraryTouch(checked ? 0xff23363d : LIBRARY_SURFACE, 20));
            }
        };
        for (int index = 0; index < LIST_COLORS.length; index++) {
            int choice = LIST_COLORS[index];
            Button swatch = widgets.button("●", () -> {
                color[0] = choice;
                refresh.run();
            });
            swatch.setMinWidth(0);
            swatch.setMinimumWidth(0);
            swatch.setPadding(0, 0, 0, 0);
            swatch.setTextColor(choice);
            swatch.setContentDescription(widgets.get(LIST_COLOR_NAMES[index]));
            addEditorOption(colors, swatch);
        }
        for (SavedSession.ListIcon option : options) {
            ImageView iconOption = libraryAction(listGlyph(option), listIconLabel(option), () -> {
                icon[0] = option;
                emoji.setText("");
                refresh.run();
            });
            addEditorOption(icons, iconOption);
        }
        fields.addView(widgets.text(widgets.get(R.string.reading_list_color), 13, SECONDARY, true));
        fields.addView(colors);
        fields.addView(widgets.text(widgets.get(R.string.reading_list_icon_label), 13, SECONDARY, true));
        fields.addView(icons);
        fields.addView(emoji);
        emoji.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { refresh.run(); }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });
        refresh.run();
        ScrollView scroll = new ScrollView(context);
        scroll.addView(fields);
        int submit = current != null ? R.string.reading_save : saveDestination == null
                ? R.string.reading_done : R.string.reading_destination_create_save;
        AlertDialog editor = new AlertDialog.Builder(context)
                .setTitle(current == null ? R.string.reading_add_list : R.string.reading_edit_list)
                .setView(scroll).setNegativeButton(R.string.close, null)
                .setPositiveButton(submit, null).create();
        editor.setOnShowListener(ignored -> editor.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            String name = title.getText().toString().trim();
            if (name.isEmpty()) {
                title.setError(widgets.get(R.string.reading_list_name));
                return;
            }
            String mark = firstGrapheme(emoji.getText().toString());
            editor.dismiss();
            if (saveDestination != null) {
                for (SavedSession.UserList list : visibleLists()) {
                    if (list.name.toLowerCase(widgets.locale()).equals(name.toLowerCase(widgets.locale()))) {
                        saveDestination.accept(list);
                        return;
                    }
                }
                saveDestination.accept(saved.createList(name, mark, icon[0], color[0]));
            } else if (current == null) {
                SavedSession.UserList list = saved.createList(name, mark, icon[0], color[0]);
                saved.mode = SavedSession.Mode.LISTS;
                openList(list.id);
            } else {
                saved.updateList(current, name, mark, icon[0], color[0]);
                host.render();
            }
        }));
        editor.show();
    }

    private void addEditorOption(LinearLayout row, View option) {
        LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(0, widgets.dp(44), 1);
        position.setMarginEnd(widgets.dp(3));
        row.addView(option, position);
    }

    static SavedSession.Reference postReference(String id) {
        return new SavedSession.Reference(SavedSession.Source.POST, "", id);
    }
}
