package dev.enodia.spaces.demo;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

import dev.enodia.spaces.demo.PublicationDraft.Audience;
import dev.enodia.spaces.demo.PublicationDraft.CollectionItem;
import dev.enodia.spaces.demo.PublicationDraft.Field;
import dev.enodia.spaces.demo.PublicationDraft.Format;
import dev.enodia.spaces.demo.PublicationDraft.ListStyle;
import dev.enodia.spaces.demo.PublicationDraft.Source;

/** Full-screen local composer using the agreed publication format definitions. */
final class PublicationEditorFlow {
    private static final int SURFACE = 0xff222831;
    private static final int PRIMARY = 0xffedf2f6;
    private static final int SECONDARY = 0xffaab4bf;
    private static final int ACCENT = 0xffa7d9f4;

    private static final String[] DEMO_PHOTOS = {"identity_lake", "feed_7a774783a8646b899994",
            "feed_e35387073ed48b8ab001", "identity_career_trail_cover", "identity_workspace",
            "feed_d0d8a3af212241dbdc6d"};
    private static final int[] PHOTO_NAMES = {R.string.compose_photo_lake, R.string.compose_photo_forest,
            R.string.compose_photo_cabin, R.string.compose_photo_trail, R.string.compose_photo_workspace,
            R.string.compose_photo_books};

    private final Context context;
    private final PublicationDraft draft;
    private final List<Source> sources;
    private final Runnable close;
    private final Consumer<Source> publish;
    private final LinearLayout fields;
    private final ScrollView scroll;

    PublicationEditorFlow(Context context, PublicationDraft draft, List<Source> sources, Runnable close,
                          Consumer<Source> publish) {
        this.context = context;
        this.draft = draft;
        this.sources = sources;
        this.close = close;
        this.publish = publish;
        fields = column();
        scroll = new ScrollView(context);
    }

    View view() {
        LinearLayout root = column();
        root.setBackgroundColor(0xff111315);
        root.setFocusableInTouchMode(true);
        LinearLayout header = new LinearLayout(context);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(8), 0, dp(16), 0);
        Button dismiss = button("×", close);
        dismiss.setContentDescription(context.getString(R.string.close));
        dismiss.setTextSize(27);
        header.addView(dismiss, new LinearLayout.LayoutParams(dp(48), dp(48)));
        header.addView(text(context.getString(R.string.compose_title), 20, PRIMARY, true),
                new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(header, new LinearLayout.LayoutParams(-1, dp(56)));
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        fields.setPadding(dp(16), dp(8), dp(16), dp(20));
        scroll.addView(fields, new ScrollView.LayoutParams(-1, -2));
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        drawForm();
        scroll.setOnScrollChangeListener((view, x, y, oldX, oldY) -> draft.scrollPosition = y);
        return root;
    }

    private void drawForm() {
        int offset = draft.scrollPosition;
        fields.removeAllViews();
        Source source = sources.get(0);
        for (Source candidate : sources) {
            if (draft.matches(candidate)) {
                source = candidate;
                break;
            }
        }
        if (!draft.matches(source)) {
            draft.chooseSource(source);
        } else if (!source.audiences.contains(draft.audience)) {
            draft.chooseAudience(source.audiences.get(0));
        }
        Source current = source;
        LinearLayout top = new LinearLayout(context);
        top.setBaselineAligned(false);
        top.addView(picker(R.string.compose_source, current.name, current.artwork, () ->
                choose(R.string.compose_source, sources, current, option -> option.name + "\n"
                        + context.getString(option.space ? R.string.compose_space_wall : R.string.compose_personal_wall),
                        draft::chooseSource)), new LinearLayout.LayoutParams(0, -1, 1));
        LinearLayout.LayoutParams formatPosition = new LinearLayout.LayoutParams(0, -1, 1);
        formatPosition.setMarginStart(dp(8));
        top.addView(picker(R.string.compose_format, context.getString(draft.format.label), () ->
                choose(R.string.compose_format, Arrays.asList(Format.values()), draft.format,
                        option -> context.getString(option.label) + "\n" + context.getString(option.hint),
                        option -> draft.format = option)), formatPosition);
        add(fields, top, 0);

        LinearLayout writing = panel();
        if (draft.format != Format.RECORD) {
            add(writing, text(context.getString(draft.format.hint), 13, ACCENT, false), 0);
        }
        field(writing, Field.TITLE, draft.format == Format.RECORD ? R.string.compose_title_optional : R.string.compose_heading,
                draft.format == Format.RECORD ? R.string.compose_title_placeholder : 0, false);
        if (draft.format != Format.RECORD) {
            field(writing, Field.SUBTITLE, R.string.compose_subtitle, 0, false);
        }
        specific(writing);
        field(writing, Field.BODY, bodyLabel(), draft.format.hasPages() ? R.string.compose_pages_placeholder
                : R.string.compose_body_placeholder, true);
        if (draft.format == Format.RECORD) {
            add(writing, picker(R.string.compose_presentation,
                    context.getString(draft.quote ? R.string.compose_quote : R.string.compose_plain), () ->
                            choose(R.string.compose_presentation, Arrays.asList(false, true), draft.quote,
                                    quote -> context.getString(quote ? R.string.compose_quote : R.string.compose_plain),
                                    quote -> draft.quote = quote)), 9);
        }
        add(fields, writing, 12);

        LinearLayout media = panel();
        label(media, R.string.compose_photos);
        for (int index = 0; index < draft.photos.size(); index++) {
            int position = index;
            String photo = draft.photos.get(index);
            LinearLayout selected = new LinearLayout(context);
            selected.setGravity(Gravity.CENTER_VERTICAL);
            ImageView image = thumbnail(photo);
            selected.addView(image, new LinearLayout.LayoutParams(dp(58), dp(50)));
            TextView description = text(photoName(photo), 14, PRIMARY, false);
            LinearLayout.LayoutParams descriptionPosition = new LinearLayout.LayoutParams(0, -2, 1);
            descriptionPosition.setMarginStart(dp(8));
            selected.addView(description, descriptionPosition);
            Button remove = button("×", () -> {
                draft.photos.remove(position);
                drawForm();
            });
            remove.setContentDescription(context.getString(R.string.compose_remove_photo, photoName(photo)));
            selected.addView(remove, new LinearLayout.LayoutParams(dp(48), dp(48)));
            add(media, selected, 6);
        }
        add(media, button(context.getString(R.string.compose_add_photo), this::showPhotos), 7);
        add(media, text(context.getString(draft.format.photoLimit() == 20 ? R.string.compose_step_photos
                : R.string.compose_record_photos), 12, SECONDARY, false), 4);
        add(fields, media, 12);

        LinearLayout visibility = panel();
        add(visibility, picker(R.string.compose_audience, context.getString(draft.audience.label), () ->
                choose(R.string.compose_audience, current.audiences, draft.audience,
                        option -> context.getString(option.label), draft::chooseAudience)), 0);
        CheckBox recommendations = new CheckBox(context);
        recommendations.setText(R.string.compose_recommend);
        recommendations.setTextColor(PRIMARY);
        recommendations.setButtonTintList(ColorStateList.valueOf(ACCENT));
        recommendations.setChecked(draft.recommended);
        recommendations.setEnabled(draft.audience == Audience.PUBLIC);
        recommendations.setOnCheckedChangeListener((view, checked) -> draft.recommended = checked);
        add(visibility, recommendations, 5);
        add(visibility, text(context.getString(draft.audience == Audience.PUBLIC ? R.string.compose_recommend_hint
                : R.string.compose_recommend_disabled), 12, SECONDARY, false), 0);
        add(fields, visibility, 12);

        TextView error = text("", 14, 0xffffa69d, false);
        error.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        error.setVisibility(View.GONE);
        add(fields, error, 12);
        Button submit = button(context.getString(R.string.compose_publish), () -> {
            int problem = draft.error(current);
            if (problem == 0) {
                publish.accept(current);
            } else {
                error.setText(problem);
                error.setVisibility(View.VISIBLE);
            }
        });
        submit.setBackground(shape(ACCENT));
        submit.setTextColor(0xff152530);
        add(fields, submit, 8);
        scroll.post(() -> scroll.scrollTo(0, offset));
    }

    private void specific(LinearLayout body) {
        switch (draft.format) {
            case CHECKLIST:
                add(body, picker(R.string.compose_list_style, context.getString(draft.listStyle.label), () ->
                        choose(R.string.compose_list_style, Arrays.asList(ListStyle.values()), draft.listStyle,
                                choice -> context.getString(choice.label), choice -> draft.listStyle = choice)), 8);
                field(body, Field.ITEMS, R.string.compose_items, R.string.compose_lines, true);
                break;
            case POLL:
                field(body, Field.ITEMS, R.string.compose_answers, R.string.compose_poll_lines, true);
                break;
            case PERSPECTIVES:
                label(body, R.string.compose_first);
                field(body, Field.FIRST_TITLE, R.string.compose_heading, 0, false);
                field(body, Field.FIRST_ARGUMENT, R.string.compose_argument, 0, true);
                label(body, R.string.compose_second);
                field(body, Field.SECOND_TITLE, R.string.compose_heading, 0, false);
                field(body, Field.SECOND_ARGUMENT, R.string.compose_argument, 0, true);
                break;
            case COLLECTION:
                for (CollectionItem item : draft.collection) {
                    label(body, R.string.compose_collection_item);
                    input(body, R.string.compose_heading, 0, false, 120, item.title, value -> item.title = value);
                    input(body, R.string.compose_item_summary, 0, false, 240, item.meta, value -> item.meta = value);
                    input(body, R.string.compose_item_detail, 0, true, 3000, item.detail, value -> item.detail = value);
                    add(body, button(context.getString(R.string.compose_remove_item), () -> {
                        draft.collection.remove(item);
                        drawForm();
                    }), 5);
                }
                add(body, button(context.getString(R.string.compose_add_item), () -> {
                    draft.collection.add(new CollectionItem());
                    drawForm();
                }), 5);
                break;
            case EVENT:
                dateAndTime(body);
                field(body, Field.LOCATION, R.string.compose_location, 0, false);
                break;
            default:
                break;
        }
    }

    private int bodyLabel() {
        switch (draft.format) {
            case RECORD: return R.string.compose_body;
            case GUIDE: return R.string.compose_steps;
            case LONGREAD: return R.string.compose_pages;
            case SERIAL: return R.string.compose_episodes;
            case EVENT: return R.string.compose_event_body;
            default: return R.string.compose_explanation;
        }
    }

    private void dateAndTime(LinearLayout body) {
        java.util.Locale language = context.getResources().getConfiguration().getLocales().get(0);
        LocalDate date = draft.eventDate == null ? LocalDate.now() : draft.eventDate;
        LocalTime time = draft.eventTime == null ? LocalTime.now() : draft.eventTime;
        DateTimeFormatter dateFormat = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(language);
        DateTimeFormatter timeFormat = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(language);
        add(body, picker(R.string.compose_date, draft.eventDate == null ? "" : dateFormat.format(date), () ->
                new DatePickerDialog(context, (view, year, month, day) -> {
                    draft.eventDate = LocalDate.of(year, month + 1, day);
                    drawForm();
                }, date.getYear(), date.getMonthValue() - 1, date.getDayOfMonth()).show()), 8);
        add(body, picker(R.string.compose_time, draft.eventTime == null ? "" : timeFormat.format(time), () ->
                new TimePickerDialog(context, (view, hour, minute) -> {
                    draft.eventTime = LocalTime.of(hour, minute);
                    drawForm();
                }, time.getHour(), time.getMinute(), android.text.format.DateFormat.is24HourFormat(context)).show()), 6);
        add(body, text(context.getString(R.string.compose_zone, ZoneId.systemDefault().getId()), 12, SECONDARY, false), 3);
    }

    private void field(LinearLayout parent, Field key, int caption, int hint, boolean multiline) {
        input(parent, caption, hint, multiline, multiline ? 15000 : 240, draft.value(key),
                value -> draft.fields.put(key, value));
    }

    private void input(LinearLayout parent, int caption, int hint, boolean multiline, int limit, String value,
                       Consumer<String> change) {
        label(parent, caption);
        EditText field = new EditText(context);
        field.setBackground(shape(0xff171c23));
        field.setPadding(dp(12), dp(10), dp(12), dp(10));
        field.setTextColor(PRIMARY);
        field.setHintTextColor(SECONDARY);
        field.setTextSize(15);
        field.setContentDescription(context.getString(caption));
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                | (multiline ? InputType.TYPE_TEXT_FLAG_MULTI_LINE : 0));
        field.setGravity(Gravity.TOP | Gravity.START);
        field.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        field.setImeOptions(field.getImeOptions() | android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        if (multiline) {
            field.setMinLines(3);
        } else {
            field.setSingleLine(true);
        }
        field.setFilters(new InputFilter[] {new InputFilter.LengthFilter(limit)});
        if (hint != 0) {
            field.setHint(hint);
        }
        field.setText(value);
        field.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence text, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence text, int start, int before, int count) {
                change.accept(text.toString());
            }
            @Override public void afterTextChanged(Editable text) { }
        });
        add(parent, field, 5);
    }

    private void showPhotos() {
        if (draft.photos.size() >= draft.format.photoLimit()) {
            new AlertDialog.Builder(context).setMessage(R.string.compose_error_photo_limit)
                    .setPositiveButton(R.string.close, null).show();
            return;
        }
        LinearLayout list = column();
        ScrollView photos = new ScrollView(context);
        photos.addView(list);
        AlertDialog dialog = new AlertDialog.Builder(context).setTitle(R.string.compose_demo_photos)
                .setView(photos).setNegativeButton(R.string.close, null).create();
        for (String key : DEMO_PHOTOS) {
            LinearLayout row = new LinearLayout(context);
            row.setPadding(dp(14), dp(7), dp(14), dp(7));
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setContentDescription(photoName(key));
            row.setFocusable(true);
            row.setOnClickListener(view -> {
                draft.photos.add(key);
                dialog.dismiss();
                drawForm();
            });
            row.addView(thumbnail(key), new LinearLayout.LayoutParams(dp(70), dp(52)));
            TextView name = text(photoName(key), 15, PRIMARY, false);
            LinearLayout.LayoutParams namePosition = new LinearLayout.LayoutParams(0, -2, 1);
            namePosition.setMarginStart(dp(12));
            row.addView(name, namePosition);
            add(list, row, 0);
        }
        dialog.show();
    }

    private ImageView thumbnail(String key) {
        ImageView thumbnail = new ImageView(context);
        thumbnail.setScaleType(ImageView.ScaleType.CENTER_CROP);
        int image = DemoResources.drawable(key);
        thumbnail.setImageResource(image);
        thumbnail.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return thumbnail;
    }

    private String photoName(String key) {
        int index = Arrays.asList(DEMO_PHOTOS).indexOf(key);
        return context.getString(index < 0 ? R.string.compose_photos : PHOTO_NAMES[index]);
    }

    private <T> void choose(int title, List<T> options, T current, Function<T, String> label,
                            Consumer<T> selected) {
        String[] names = new String[options.size()];
        for (int index = 0; index < names.length; index++) {
            names[index] = label.apply(options.get(index));
        }
        new AlertDialog.Builder(context).setTitle(title)
                .setSingleChoiceItems(names, options.indexOf(current), (dialog, value) -> {
                    selected.accept(options.get(value));
                    dialog.dismiss();
                    drawForm();
                }).setNegativeButton(R.string.close, null).show();
    }

    private View picker(int label, String value, Runnable open) {
        return picker(label, value, "", open);
    }

    private View picker(int label, String value, String artwork, Runnable open) {
        LinearLayout chip = panel();
        chip.setMinimumHeight(dp(50));
        LinearLayout copy = chip;
        if (!artwork.isEmpty()) {
            chip.setOrientation(LinearLayout.HORIZONTAL);
            chip.setGravity(Gravity.CENTER_VERTICAL);
            chip.addView(thumbnail(artwork), new LinearLayout.LayoutParams(dp(31), dp(31)));
            copy = column();
            LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(0, -2, 1);
            position.setMarginStart(dp(7));
            chip.addView(copy, position);
        }
        copy.addView(text(context.getString(label), 12, SECONDARY, false));
        if (!value.isEmpty()) {
            add(copy, text(value, 15, PRIMARY, true), 2);
        }
        chip.setContentDescription(value.isEmpty() ? context.getString(label)
                : context.getString(R.string.compose_picker_description, context.getString(label), value));
        chip.setFocusable(true);
        chip.setOnClickListener(view -> open.run());
        return chip;
    }

    private void label(LinearLayout parent, int caption) {
        add(parent, text(context.getString(caption), 13, SECONDARY, true), 10);
    }

    private Button button(String label, Runnable press) {
        Button button = new Button(context);
        button.setAllCaps(false);
        button.setText(label);
        button.setTextColor(ACCENT);
        button.setMinHeight(dp(46));
        button.setBackground(shape(SURFACE));
        button.setOnClickListener(view -> press.run());
        return button;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView text = new TextView(context);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);
        if (bold) {
            text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return text;
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private LinearLayout panel() {
        LinearLayout panel = column();
        panel.setPadding(dp(11), dp(9), dp(11), dp(12));
        panel.setBackground(shape(SURFACE));
        return panel;
    }

    private GradientDrawable shape(int color) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(14));
        return drawable;
    }

    private void add(LinearLayout parent, View view, int top) {
        LinearLayout.LayoutParams placement = new LinearLayout.LayoutParams(-1, -2);
        placement.topMargin = dp(top);
        parent.addView(view, placement);
    }

    private int dp(int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
