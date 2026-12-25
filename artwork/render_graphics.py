import datetime
import io
import math
import os
import random
import re
import subprocess
import sys
import tempfile
import xml.etree.ElementTree as ET

ARTWORK = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(ARTWORK)
FONTS = os.path.join(ARTWORK, "fonts")
ICON = os.path.join(ROOT, "app", "src", "main", "res", "drawable", "ic_launcher_foreground.xml")
LISTING = os.path.join(ROOT, "fastlane", "metadata", "android", "en-US")
ANDROID = "{http://schemas.android.com/apk/res/android}"

FEATURE_GRAPHIC = os.path.join("fastlane", "metadata", "android", "en-US", "images", "featureGraphic.png")
GITHUB_PREVIEW = os.path.join("artwork", "GitHub social media preview.png")
SIGNATURE = "tkuenneth.dev"

TEXT_FAMILY = "Barlow"
DIGIT_FAMILY = "Barlow Condensed"

ICON_SIZE = 167.75
SHEETS_WIDTH = 1024
PLAY_CUTOFF = 0.15
PREVIEW_MARGIN = 0.05
SENTENCE_TOP = 98
SENTENCE_BASELINE = 132
SENTENCE_SIZE = 46
DAYS = ("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
DAY_WIDTH = 152
DAY_HEIGHT = 212
DAY_TOP = 206
DAY_GAP = 13
DAY_ROUNDING = 14
DAY_HEADER = 46
DAY_NAME_SIZE = 27
LETTER_SIZE = 166
LETTER_BASELINE = 181
DAY_ICON_SIZE = 146
DAY_ICON_TOP = 56
ENTRY_FIRST_DAY = 1
ENTRY_LAST_DAY = 5
ENTRY_TOP = 452
ENTRY_HEIGHT = 66
ENTRY_ROUNDING = 10
ENTRY_SIZE = 42
SHEET_WIDTH = 150
SHEET_HEIGHT = 184
SHEET_STEP_X = 138
SHEET_STEP_Y = 150
SHEET_JITTER = 26
SHEET_TILT = 26
FIRST_DAY = datetime.date(2026, 1, 1)
DAYS_BETWEEN_SHEETS = 17
SEED = 29

LIGHT_VIOLET = "#4A1FB8"
DARK_VIOLET = "#290870"
NEAR_BLACK = "#100502"
SHEET_VIOLETS = ["#4B2C9E", "#54349F", "#432692", "#5C3BAE"]
SHEET_EDGE = "#7B5BD0"
SHEET_INK = "#A48BE6"
SUNDAY_CORAL = "#FF5A6E"
WHITE = "#FFFFFF"
SOFT_WHITE = "#DDD2FF"
LAVENDER = "#E9DDFF"
DAY_VIOLET = "#5C3BAE"
DAY_EDGE = "#8E6FE0"
DAY_HEAD_VIOLET = "#7B5BD0"


def text(x, y, size, content, colour, family=TEXT_FAMILY, weight=500, anchor="start"):
    return ('<text x="%.2f" y="%.2f" font-family="%s" font-weight="%d" font-size="%.2f" text-anchor="%s" fill="%s">%s</text>'
            % (x, y, family, weight, size, anchor, colour, content))


def calendar_sheet_with_month_day_weekday_and_week(x, y, tilt, day, paper):
    middle = SHEET_WIDTH / 2
    ink = SUNDAY_CORAL if day.isoweekday() == 7 else SHEET_INK
    return "\n".join([
        '<g transform="translate(%.2f %.2f) rotate(%.2f) translate(%.2f %.2f)">' % (x, y, tilt, -middle, -SHEET_HEIGHT / 2),
        '<rect x="3" y="7" width="%d" height="%d" rx="12" fill="%s" opacity="0.45" filter="url(#soft)"/>'
        % (SHEET_WIDTH, SHEET_HEIGHT, NEAR_BLACK),
        '<rect width="%d" height="%d" rx="12" fill="%s" stroke="%s" stroke-width="1"/>'
        % (SHEET_WIDTH, SHEET_HEIGHT, paper, SHEET_EDGE),
        text(middle, 32, 20, day.strftime("%B"), SHEET_INK, anchor="middle"),
        text(middle, 128, 122, str(day.day), ink, DIGIT_FAMILY, 700, "middle"),
        text(middle, 152, 19, day.strftime("%A"), ink, anchor="middle"),
        text(middle, 172, 13, "Week %d" % day.isocalendar()[1], SHEET_INK, anchor="middle"),
        "</g>",
    ])


def scattered_tilted_calendar_sheets_filling_the_background(width, height, scale):
    chance = random.Random(SEED)
    places = [(column, row)
              for row in range(-1, math.ceil(height / scale / SHEET_STEP_Y) + 1)
              for column in range(-1, math.ceil(width / scale / SHEET_STEP_X) + 1)]
    chance.shuffle(places)
    drawn = []
    for index, (column, row) in enumerate(places):
        day = FIRST_DAY + datetime.timedelta(days=index * DAYS_BETWEEN_SHEETS)
        drawn.append(calendar_sheet_with_month_day_weekday_and_week(
            (column + 0.5) * SHEET_STEP_X + chance.uniform(-SHEET_JITTER, SHEET_JITTER),
            (row + 0.5) * SHEET_STEP_Y + chance.uniform(-SHEET_JITTER, SHEET_JITTER),
            chance.uniform(-SHEET_TILT, SHEET_TILT), day, SHEET_VIOLETS[index % len(SHEET_VIOLETS)]))
    return '<g transform="scale(%.4f)">\n%s\n</g>' % (scale, "\n".join(drawn))


def app_icon_a_stack_of_turned_calendar_sheets(x, y, size):
    paths = [(path.get(ANDROID + "pathData"), path.get(ANDROID + "fillColor"))
             for path in ET.parse(ICON).getroot().iter("path")]
    outline = "\n".join('<path d="%s" fill="%s" stroke="%s" stroke-width="1"/>'
                        % (re.sub(r"\s+", " ", data), fill, "#000000" if fill == "#ffffff" else "none")
                        for data, fill in paths)
    scale = size / ICON_SIZE
    place = 'translate(%.2f %.2f) scale(%.4f)' % (x, y, scale)
    shadow = "\n".join('<path d="%s"/>' % re.sub(r"\s+", " ", data) for data, fill in paths if fill == "#ffffff")
    return "\n".join([
        '<g transform="translate(0 %.2f) %s" fill="%s" opacity="0.6" filter="url(#deep)">\n%s\n</g>'
        % (size * 0.04, place, NEAR_BLACK, shadow),
        '<g transform="%s">\n%s\n</g>' % (place, outline),
    ])


def card(x, y, width, height, rounding, fill, edge="none"):
    return "\n".join([
        '<rect x="%.2f" y="%.2f" width="%d" height="%d" rx="%d" fill="%s" opacity="0.5" filter="url(#soft)"/>'
        % (x, y + 6, width, height, rounding, NEAR_BLACK),
        '<rect x="%.2f" y="%.2f" width="%d" height="%d" rx="%d" fill="%s" stroke="%s" stroke-width="1.5"/>'
        % (x, y, width, height, rounding, fill, edge),
    ])


def day_left(index):
    return index * (DAY_WIDTH + DAY_GAP)


def day_of_the_week_as_a_card_with_its_name_on_top(index, content):
    x = day_left(index)
    corner = DAY_ROUNDING
    head = SUNDAY_CORAL if index == len(DAYS) - 1 else DAY_HEAD_VIOLET
    return "\n".join([
        card(x, DAY_TOP, DAY_WIDTH, DAY_HEIGHT, corner, DAY_VIOLET, DAY_EDGE),
        '<path d="M%.2f %d v-%d a%d %d 0 0 1 %d -%d h%d a%d %d 0 0 1 %d %d v%d z" fill="%s"/>'
        % (x, DAY_TOP + DAY_HEADER, DAY_HEADER - corner, corner, corner, corner, corner, DAY_WIDTH - 2 * corner,
           corner, corner, corner, corner, DAY_HEADER - corner, head),
        text(x + DAY_WIDTH / 2, DAY_TOP + 33, DAY_NAME_SIZE, DAYS[index], WHITE, weight=700, anchor="middle"),
        content,
    ])


def app_name_with_one_letter_per_day_and_the_app_icon_on_sunday():
    name = listing("title.txt")
    if len(name) != len(DAYS) - 1:
        sys.exit("The name %s does not fill the days before Sunday" % name)
    letters = [day_of_the_week_as_a_card_with_its_name_on_top(index, text(day_left(index) + DAY_WIDTH / 2, DAY_TOP + LETTER_BASELINE, LETTER_SIZE, letter, WHITE,
                               weight=700, anchor="middle"))
               for index, letter in enumerate(name)]
    sunday = len(DAYS) - 1
    place = day_left(sunday) + (DAY_WIDTH - DAY_ICON_SIZE) / 2
    return letters + [day_of_the_week_as_a_card_with_its_name_on_top(sunday, app_icon_a_stack_of_turned_calendar_sheets(place, DAY_TOP + DAY_ICON_TOP, DAY_ICON_SIZE))]


def calendar_entry_below_the_week_from_tuesday_to_saturday_with_the_signature():
    left = day_left(ENTRY_FIRST_DAY)
    width = day_left(ENTRY_LAST_DAY) + DAY_WIDTH - left
    return [
        card(left, ENTRY_TOP, width, ENTRY_HEIGHT, ENTRY_ROUNDING, LAVENDER),
        text(left + width / 2, ENTRY_TOP + 47, ENTRY_SIZE, SIGNATURE, DARK_VIOLET, weight=700, anchor="middle"),
    ]


def listing(name):
    return io.open(os.path.join(LISTING, name), encoding="utf-8").read().strip()


def violet_ground_lighter_at_the_top_left(width, height):
    return '<rect width="%d" height="%d" fill="url(#ground)"/>' % (width, height)


def dark_veil_that_calms_the_middle(width, height):
    return '<rect width="%d" height="%d" fill="url(#calm)"/>' % (width, height)


def one_sentence_above_the_week(middle):
    return text(middle, SENTENCE_BASELINE, SENTENCE_SIZE, listing("short_description.txt"), SOFT_WHITE, anchor="middle")


def graphic(width, height, margin):
    content_width = day_left(len(DAYS)) - DAY_GAP
    content_height = ENTRY_TOP + ENTRY_HEIGHT - SENTENCE_TOP
    free = 1 - 2 * margin
    scale = min(width * free / content_width, height * free / content_height)
    left = (width - content_width * scale) / 2
    top = (height - content_height * scale) / 2 - SENTENCE_TOP * scale
    lines = [
        '<svg xmlns="http://www.w3.org/2000/svg" width="%d" height="%d" viewBox="0 0 %d %d">' % (width, height, width, height),
        "<defs>",
        '<linearGradient id="ground" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="%s"/><stop offset="1" stop-color="%s"/></linearGradient>' % (LIGHT_VIOLET, DARK_VIOLET),
        '<radialGradient id="calm" gradientUnits="userSpaceOnUse" cx="%d" cy="%d" r="%d"><stop offset="0" stop-color="%s" stop-opacity="0.94"/><stop offset="0.55" stop-color="%s" stop-opacity="0.80"/><stop offset="1" stop-color="%s" stop-opacity="0.15"/></radialGradient>'
        % (width / 2, height / 2, width * 0.62, DARK_VIOLET, DARK_VIOLET, DARK_VIOLET),
        '<filter id="soft" x="-20%" y="-20%" width="140%" height="140%"><feGaussianBlur stdDeviation="6"/></filter>',
        '<filter id="deep" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="7"/></filter>',
        "</defs>",
        violet_ground_lighter_at_the_top_left(width, height),
        scattered_tilted_calendar_sheets_filling_the_background(width, height, width / SHEETS_WIDTH),
        dark_veil_that_calms_the_middle(width, height),
        '<g transform="translate(%.2f %.2f) scale(%.4f)">' % (left, top, scale),
        one_sentence_above_the_week(content_width / 2),
        *app_name_with_one_letter_per_day_and_the_app_icon_on_sunday(),
        *calendar_entry_below_the_week_from_tuesday_to_saturday_with_the_signature(),
        "</g>",
        "</svg>",
    ]
    return "\n".join(lines) + "\n"


def font_environment(folder):
    configuration = os.path.join(folder, "fonts.conf")
    io.open(configuration, "w", encoding="utf-8").write(
        '<?xml version="1.0"?><!DOCTYPE fontconfig SYSTEM "fonts.dtd"><fontconfig><dir>%s</dir><cachedir>%s</cachedir></fontconfig>'
        % (FONTS, os.path.join(folder, "cache")))
    return dict(os.environ, FONTCONFIG_FILE=configuration, PANGOCAIRO_BACKEND="fc")


def write(root, target, width, height, svg):
    png = os.path.join(root, target)
    os.makedirs(os.path.dirname(png), exist_ok=True)
    with tempfile.TemporaryDirectory() as folder:
        source = os.path.join(folder, "graphic.svg")
        rendered = os.path.join(folder, "graphic.png")
        io.open(source, "w", encoding="utf-8", newline="\n").write(svg)
        subprocess.run(["rsvg-convert", "-w", str(width), "-h", str(height), "-o", rendered, source],
                       check=True, env=font_environment(folder))
        subprocess.run(["magick", rendered, "-strip", "-alpha", "off", "PNG24:" + png], check=True)
    print("wrote %s" % target.replace(os.sep, "/"))


output = sys.argv[1] if len(sys.argv) > 1 else ROOT
write(output, FEATURE_GRAPHIC, 1024, 500, graphic(1024, 500, PLAY_CUTOFF))
write(output, GITHUB_PREVIEW, 1280, 640, graphic(1280, 640, PREVIEW_MARGIN))
