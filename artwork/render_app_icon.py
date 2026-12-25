import os
import re
import struct
import subprocess
import sys
import tempfile
import xml.etree.ElementTree as ElementTree

ARTWORK = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(ARTWORK)
RES = os.path.join("app", "src", "main", "res")
DRAWABLE = os.path.join(RES, "drawable")
STORE_ICON = os.path.join("fastlane", "metadata", "android", "en-US", "images", "icon.png")

LIGHT_GREY_GROUND = "#D9D9D6"
DRAWING_WIDTH, DRAWING_HEIGHT = 167.74675, 167.06944

LAYER_SIZE = 108
LAYER_SCALE = "0.39345026"
LAYER_LEFT, LAYER_TOP = 21, 21.133244
LAYER_CROP = 18
TILE = 72
TILE_MARGIN = 10.08
TILE_ROUNDING = 5.76
ANDROID_7_DP = 48

STORE_SIZE = 512
STORE_DRAWING_WIDTH = 486
FAVICON_SIZE = 32
FAVICON_DRAWING_WIDTH = 30

TRANSPARENT = "#00000000"
SVG = "{http://www.w3.org/2000/svg}"
UNCHANGED = (1, 0, 0, 1, 0, 0)
POINTS_PER_SEGMENT = {"M": 1, "L": 1, "H": 1, "V": 1, "Q": 2, "C": 3}

THEMED_LAYER = '''<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
  <path
      android:pathData="%s"
      android:strokeLineJoin="miter"
      android:strokeWidth="1"
      android:fillColor="#000000"
      android:strokeColor="#00000000"
      android:strokeLineCap="butt"/>
</vector>
'''

ADAPTIVE_ICON = '''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/ic_launcher_background"/>
    <foreground android:drawable="@drawable/ic_launcher_foreground"/>
    <monochrome android:drawable="@drawable/ic_tkweek_monochrome" />
</adaptive-icon>'''

BACKGROUND = '''<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="ic_launcher_background">%s</color>
</resources>''' % LIGHT_GREY_GROUND

CUSTOM_LIST_ITEM = '''<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android"
    android:shape="rectangle">
    <solid android:color="?colorPrimaryContainer" />
    <corners
        android:bottomLeftRadius="16dp"
        android:bottomRightRadius="16dp"
        android:topLeftRadius="16dp"
        android:topRightRadius="16dp" />
</shape>
'''

LIST_ACTIVATED_BACKGROUND = '''<?xml version="1.0" encoding="utf-8"?>
<selector xmlns:android="http://schemas.android.com/apk/res/android">

    <item android:drawable="@drawable/custom_list_item" android:state_activated="true" />
    <item android:drawable="@drawable/custom_list_item" android:state_pressed="true" />
    <item android:drawable="@drawable/custom_list_item" android:state_checked="true" />
    <item android:drawable="@drawable/custom_list_item" android:state_selected="true" />
    <item android:drawable="@android:color/transparent" />

</selector>
'''

ROUNDED_BACKGROUND_BOTTOM = '''<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android">
    <solid android:color="?attr/colorSecondaryContainer" />
    <corners
        android:bottomLeftRadius="8dp"
        android:bottomRightRadius="8dp" />
</shape>'''

ROUNDED_BACKGROUND_TOP = '''<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android">
    <solid android:color="?attr/colorSecondaryContainer" />
    <corners
        android:topLeftRadius="8dp"
        android:topRightRadius="8dp" />
</shape>'''

WIDGET_BACKGROUND = '''<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android">
    <solid android:color="?attr/colorSecondaryContainer" />
</shape>
'''

WHITE = "#ffffff"
BLACK = "#000000"

BACK_SHEET_TURNED_CLOCKWISE_BY_50_DEGREES = [
    ("the sheet's top left corner, rounded",
     "M 103.24904,9.4567173 C 98.38668,3.6744635 89.834184,2.9353646 84.051929,7.7977242"),
    ("the sheet's left edge, from top to bottom", "L 6.343811,73.143301"),
    ("the sheet's bottom left corner, rounded",
     "C 0.56155849,78.005659 -0.17754309,86.558159 4.6848178,92.34041"),
    ("the sheet's bottom edge, from left to right", "L 66.450367,165.7912"),
    ("the sheet's bottom right corner, rounded", "c 4.862359,5.78225 13.414852,6.52135 19.19711,1.65899"),
    ("the sheet's right edge, from bottom to top", "l 77.708113,-65.34557"),
    ("the sheet's top right corner, rounded", "c 5.78225,-4.862362 6.52135,-13.414859 1.65899,-19.197112"),
    ("the sheet's top edge, as far as the notch", "L 147.13455,61.644809"),
    ("rectangular notch in the middle of the top edge",
     "136.7065,70.413868 111.68653,40.660436 122.11458,31.891377"),
    ("the rest of the top edge, back to the start", "103.24904,9.4567173 Z"),
]

MIDDLE_SHEET_TURNED_CLOCKWISE_BY_28_DEGREES = [
    ("the sheet's top left corner, rounded",
     "M 72.608727,8.2589008 C 65.933529,4.7207227 57.727511,7.2411855 54.189332,13.916386"),
    ("the sheet's left edge, from top to bottom", "L 6.6395103,103.62486"),
    ("the sheet's bottom left corner, rounded", "c -3.5381769,6.6752 -1.0177151,14.88122 5.6574857,18.4194"),
    ("the sheet's bottom edge, from left to right", "l 84.793697,44.94475"),
    ("the sheet's bottom right corner, rounded", "c 6.675197,3.53817 14.881207,1.0177 18.419397,-5.65749"),
    ("the sheet's right edge, from bottom to top", "l 47.54982,-89.708472"),
    ("the sheet's top right corner, rounded", "c 3.53817,-6.6752 1.01771,-14.881218 -5.65749,-18.419396"),
    ("the sheet's top edge, as far as the notch", "L 132.85615,40.192945"),
    ("rectangular notch in the middle of the top edge",
     "126.4752,52.231386 92.126986,34.025175 98.507939,21.986735"),
    ("the rest of the top edge, back to the start", "72.608727,8.2589008 Z"),
]

FRONT_SHEET_TURNED_CLOCKWISE_BY_12_DEGREES = [
    ("the sheet's top left corner, rounded",
     "M 51.542324,14.553637 C 44.157708,12.95851 36.942863,17.61012 35.347736,24.994738"),
    ("the sheet's left edge, from top to bottom", "L 13.910719,124.23712"),
    ("the sheet's bottom left corner, rounded", "c -1.595126,7.38462 3.056484,14.59947 10.441101,16.19459"),
    ("the sheet's bottom edge, from left to right", "l 93.80528,20.26256"),
    ("the sheet's bottom right corner, rounded", "c 7.38461,1.59513 14.59945,-3.05648 16.19459,-10.4411"),
    ("the sheet's right edge, from bottom to top", "L 155.7887,51.010791"),
    ("the sheet's top right corner, rounded", "C 157.38383,43.626175 152.73222,36.41133 145.3476,34.816203"),
    ("the sheet's top edge, as far as the notch", "L 118.19264,28.95055"),
    ("rectangular notch in the middle of the top edge",
     "115.3159,42.268395 77.317274,34.060439 80.194016,20.742595"),
    ("the rest of the top edge, back to the start", "51.542324,14.553637 Z"),
]

DIGIT_2 = [
    ("the digit 2",
     "m 72.012818,47.941862 -3.0625,0 0,-7.273438 q 2.925781,-1.558594 5.878906,-2.378907 2.980469,-0.820312 5.824219,-0.820312 6.371095,0 10.062501,3.089844 3.691407,3.089844 3.691407,8.394532 0,5.988281 -8.367188,14.328126 -0.65625,0.628906 -0.984375,0.957031 l -10.308595,10.308594 17.035157,0 0,-5.03125 3.199219,0 0,9.515626 -26.332033,0 0,-2.980469 12.38672,-12.359376 q 4.101563,-4.101563 5.851563,-7.519532 1.75,-3.445313 1.75,-7.21875 0,-4.128907 -2.160156,-6.453126 -2.132813,-2.324219 -5.906251,-2.324219 -3.910156,0 -6.042969,1.941407 -2.132813,1.941406 -2.515625,5.824219 z"),
]

DIGIT_9 = [
    ("the digit 9",
     "m 126.70032,60.738738 q -1.83203,2.050781 -4.21093,3.0625 -2.37891,1.011719 -5.35938,1.011719 -6.07031,0 -9.59766,-3.664063 -3.5,-3.664063 -3.5,-10.007813 0,-6.207032 3.80078,-9.925782 3.82813,-3.746094 10.19922,-3.746094 6.91797,0 10.60938,5.167969 3.71875,5.140625 3.71875,14.710939 0,10.71875 -4.40234,16.597657 -4.40235,5.878907 -12.38672,5.878907 -2.16016,0 -4.53907,-0.410157 -2.3789,-0.410156 -4.86718,-1.230469 l 0,-6.78125 3.0625,0 q 0.35546,2.761719 2.13281,4.238282 1.77734,1.476562 4.75781,1.476562 5.30469,0 7.90235,-3.992188 2.59765,-4.019531 2.67968,-12.386719 z"),
    ("hole in the 9",
     "M 117.8136,40.176236 q -3.88281,0 -5.96093,2.843751 -2.05079,2.816406 -2.05079,8.121094 0,5.304688 2.05079,8.148438 2.07812,2.84375 5.96093,2.84375 3.88282,0 5.9336,-2.734375 2.07812,-2.761719 2.07812,-7.929688 0,-5.441407 -2.07812,-8.367188 -2.07813,-2.925782 -5.9336,-2.925782 z"),
]

LETTER_A = [
    ("hole in the A", "m 71.838394,104.53034 8.5625,0 -4.28125,-11.093748 -4.28125,11.093748 z"),
    ("the letter A",
     "m -6.59375,8.45313 0,-1.65625 2.046875,0 8.3125,-21.671878 2.625,0 8.328125,21.671878 2.296875,0 0,1.65625 -8.484375,0 0,-1.65625 2.59375,0 -1.953125,-5.125 -9.8125,0 -1.953125,5.125 2.5625,0 0,1.65625 -6.5625,0 z"),
]

LETTER_U = [
    ("the letter u",
     "m 99.885269,96.374092 5.375001,0 0,14.953128 2.71875,0 0,1.65625 -5.59375,0 0,-2.9375 q -0.79688,1.65625 -2.0625,2.53125 -1.265626,0.85937 -2.937501,0.85937 -2.765625,0 -4.078125,-1.5625 -1.296875,-1.57812 -1.296875,-4.9375 l 0,-8.890623 -2.59375,0 0,-1.671875 5.484375,0 0,9.671878 q 0,3.03125 0.734375,4.15625 0.75,1.125 2.65625,1.125 2.000001,0 3.046871,-1.46875 1.04688,-1.46875 1.04688,-4.26563 l 0,-7.546873 -2.500001,0 0,-1.671875 z"),
]

LETTER_G = [
    ("the letter g",
     "m 125.97902,98.045967 0,14.578123 q 0,3.57813 -1.96875,5.51563 -1.96875,1.95312 -5.60938,1.95312 -1.64062,0 -3.14062,-0.29687 -1.5,-0.29688 -2.875,-0.89063 l 0,-3.48437 1.5,0 q 0.28125,1.625 1.32812,2.375 1.04688,0.75 3,0.75 2.53125,0 3.70313,-1.4375 1.1875,-1.42188 1.1875,-4.48438 l 0,-2.23437 q -0.84375,1.5625 -2.15625,2.3125 -1.29688,0.73437 -3.21875,0.73437 -3.0625,0 -5.01563,-2.42187 -1.9375,-2.4375 -1.9375,-6.34375 0,-3.90625 1.9375,-6.328128 1.9375,-2.421875 5.01563,-2.421875 1.92187,0 3.21875,0.75 1.3125,0.734375 2.15625,2.296875 l 0,-2.59375 5.625,0 0,1.671875 -2.75,0 z"),
    ("hole in the g",
     "m -2.875,5.812503 q 0,-2.98438 -1.15625,-4.562503 -1.14063,-1.578125 -3.32813,-1.578125 -2.21875,0 -3.35937,1.75 -1.125,1.749998 -1.125,5.203128 0,3.4375 1.125,5.20312 1.14062,1.76563 3.35937,1.76563 2.1875,0 3.32813,-1.5625 1.15625,-1.57813 1.15625,-4.57813 l 0,-1.64062 z"),
]

SINGLE_SHEET_TURNED_CLOCKWISE_BY_12_DEGREES = [
    ("narrow black rim that merges with the sheet: outer side",
     "M 47.888393,4.6115304 C 42.786742,6.6808013 39.17417,11.639448 39.093527,17.505954 L 37.692741,119.02685 c -0.10752,7.82201 6.112911,14.21192 13.93491,14.31943 l 95.957239,1.31834 c 7.822,0.10753 14.21319,-6.10647 14.32073,-13.92848 L 163.29997,19.216537 C 163.4075,11.394532 157.19349,5.0033358 149.37149,4.8958117 L 121.59311,4.5156777 121.08321,5.0065969 120.89964,18.131676 83.0295,17.61201 83.21307,4.4869334 82.715721,3.9783248 53.407824,3.5787696 c -1.955502,-0.02688 -3.818882,0.3430029 -5.519432,1.0327542 z"),
    ("narrow black rim that merges with the sheet: inner side",
     "m 0.366788,0.9230285 C 49.836172,4.8950682 51.57365,4.5532505 53.395259,4.578306 l 28.811347,0.3926338 -0.183568,13.1250802 0.497351,0.508604 38.869661,0.532217 0.50347,-0.489622 0.18357,-13.1250764 27.2754,0.374502 c 7.28642,0.1001633 13.04681,6.0145014 12.94665,13.3009224 L 160.90608,120.7236 c -0.10017,7.28642 -6.02224,13.04167 -13.30865,12.94151 l -95.957225,-1.31836 c -7.286412,-0.10015 -13.0468,-6.01449 -12.94664,-13.30092 L 40.093051,17.518508 c 0.07512,-5.464815 3.419173,-10.0654768 8.162143,-11.9839517 z"),
    ("the sheet itself, corners rounded, with the notch in its top edge",
     "m 5.14701,-1.4571148 C 45.847975,3.9736027 39.695045,9.959662 39.591201,17.513882 L 38.195658,119.03555 c -0.10384,7.55422 5.882223,13.70715 13.436438,13.81099 l 95.959694,1.31908 c 7.55421,0.10385 13.70713,-5.88221 13.81099,-13.43644 L 162.79831,19.207522 C 162.90216,11.653301 156.9161,5.5003757 149.36188,5.3965316 L 121.58325,5.0146797 121.39598,18.638394 82.524647,18.104058 82.711921,4.4803467 Z"),
]

DATE_CUT_OUT_OF_THE_SINGLE_SHEET = [
    ("opening shaped like the letter g",
     "m 125.97902,98.045967 v 14.578123 q 0,3.57813 -1.96875,5.51563 -1.96875,1.95312 -5.60938,1.95312 -1.64062,0 -3.14062,-0.29687 -1.5,-0.29688 -2.875,-0.89063 v -3.48437 h 1.5 q 0.28125,1.625 1.32812,2.375 1.04688,0.75 3,0.75 2.53125,0 3.70313,-1.4375 1.1875,-1.42188 1.1875,-4.48438 v -2.23437 q -0.84375,1.5625 -2.15625,2.3125 -1.29688,0.73437 -3.21875,0.73437 -3.0625,0 -5.01563,-2.42187 -1.9375,-2.4375 -1.9375,-6.34375 0,-3.90625 1.9375,-6.328128 1.9375,-2.421875 5.01563,-2.421875 1.92187,0 3.21875,0.75 1.3125,0.734375 2.15625,2.296875 v -2.59375 h 5.625 v 1.671875 z"),
    ("black island inside the g",
     "m -2.875,5.812503 q 0,-2.98438 -1.15625,-4.562503 -1.14063,-1.578125 -3.32813,-1.578125 -2.21875,0 -3.35937,1.75 -1.125,1.749998 -1.125,5.203128 0,3.4375 1.125,5.20312 1.14062,1.76563 3.35937,1.76563 2.1875,0 3.32813,-1.5625 1.15625,-1.57813 1.15625,-4.57813 z"),
    ("opening shaped like the letter u",
     "M 99.885269,96.374092 h 5.375001 v 14.953128 h 2.71875 v 1.65625 h -5.59375 v -2.9375 q -0.79688,1.65625 -2.0625,2.53125 -1.265626,0.85937 -2.937501,0.85937 -2.765625,0 -4.078125,-1.5625 -1.296875,-1.57812 -1.296875,-4.9375 v -8.890623 h -2.59375 v -1.671875 h 5.484375 v 9.671878 q 0,3.03125 0.734375,4.15625 0.75,1.125 2.65625,1.125 2.000001,0 3.046871,-1.46875 1.04688,-1.46875 1.04688,-4.26563 v -7.546873 h -2.500001 z"),
    ("black island inside the A", "m -28.046875,8.156248 h 8.5625 l -4.28125,-11.093748 z"),
    ("opening shaped like the letter A",
     "m -6.59375,8.45313 v -1.65625 h 2.046875 l 8.3125,-21.671878 h 2.625 l 8.328125,21.671878 h 2.296875 v 1.65625 h -8.484375 v -1.65625 h 2.59375 l -1.953125,-5.125 h -9.8125 l -1.953125,5.125 h 2.5625 v 1.65625 z"),
    ("opening shaped like the digit 9",
     "M 126.70032,60.738738 q -1.83203,2.050781 -4.21093,3.0625 -2.37891,1.011719 -5.35938,1.011719 -6.07031,0 -9.59766,-3.664063 -3.5,-3.664063 -3.5,-10.007813 0,-6.207032 3.80078,-9.925782 3.82813,-3.746094 10.19922,-3.746094 6.91797,0 10.60938,5.167969 3.71875,5.140625 3.71875,14.710939 0,10.71875 -4.40234,16.597657 -4.40235,5.878907 -12.38672,5.878907 -2.16016,0 -4.53907,-0.410157 -2.3789,-0.410156 -4.86718,-1.230469 v -6.78125 h 3.0625 q 0.35546,2.761719 2.13281,4.238282 1.77734,1.476562 4.75781,1.476562 5.30469,0 7.90235,-3.992188 2.59765,-4.019531 2.67968,-12.386719 z"),
    ("black island inside the 9",
     "M 117.8136,40.176236 q -3.88281,0 -5.96093,2.843751 -2.05079,2.816406 -2.05079,8.121094 0,5.304688 2.05079,8.148438 2.07812,2.84375 5.96093,2.84375 3.88282,0 5.9336,-2.734375 2.07812,-2.761719 2.07812,-7.929688 0,-5.441407 -2.07812,-8.367188 -2.07813,-2.925782 -5.9336,-2.925782 z"),
    ("opening shaped like the digit 2",
     "m -45.800782,7.765626 h -3.0625 v -7.273438 q 2.925781,-1.558594 5.878906,-2.378907 2.980469,-0.820312 5.824219,-0.820312 6.371095,0 10.062501,3.089844 3.691407,3.089844 3.691407,8.394532 0,5.988281 -8.367188,14.328126 -0.65625,0.628906 -0.984375,0.957031 L 74.747193,74.547332 H 91.78235 v -5.03125 h 3.199219 v 9.515626 H 68.649536 v -2.980469 l 12.38672,-12.359376 q 4.101563,-4.101563 5.851563,-7.519532 1.75,-3.445313 1.75,-7.21875 0,-4.128907 -2.160156,-6.453126 -2.132813,-2.324219 -5.906251,-2.324219 -3.910156,0 -6.042969,1.941407 -2.132813,1.941406 -2.515625,5.824219 z"),
]

EMPTY_SHEET_TURNED_CLOCKWISE_BY_12_DEGREES = [
    ("the sheet's top left corner, rounded", "M36.13,0C29.61,-0.08 23.76,4.29 22.33,10.76"),
    ("the sheet's left edge, from top to bottom", "L0.32,109.99"),
    ("the sheet's bottom left corner, rounded", "C-1.32,117.37 3.46,124.59 11.04,126.18"),
    ("the sheet's bottom edge, from left to right", "L107.34,146.44"),
    ("the sheet's bottom right corner, rounded", "C114.92,148.04 122.33,143.39 123.96,136"),
    ("the sheet's right edge, from bottom to top", "L145.97,36.77"),
    ("the sheet's top right corner, rounded", "C147.61,29.39 142.83,22.17 135.25,20.58"),
    ("the sheet's top edge, as far as the notch", "L107.38,14.71"),
    ("rectangular notch in the middle of the top edge", "L104.42,28.03L65.41,19.82L68.37,6.5"),
    ("the rest of the top edge, back to the start", "L38.95,0.31C38.01,0.12 37.06,0.01 36.13,0z"),
]


def path(steps, between=" "):
    return between.join(line for _, line in steps)


THREE_EQUAL_SHEETS_TURNED_ABOUT_THE_SAME_CENTRE = {
    "back_sheet": path(BACK_SHEET_TURNED_CLOCKWISE_BY_50_DEGREES),
    "middle_sheet": path(MIDDLE_SHEET_TURNED_CLOCKWISE_BY_28_DEGREES),
    "front_sheet": path(FRONT_SHEET_TURNED_CLOCKWISE_BY_12_DEGREES),
}

LARGE_29_ON_THE_FRONT_SHEET = {
    "digit_2": path(DIGIT_2),
    "digit_9": path(DIGIT_9),
}

SMALLER_AUG_BELOW_THE_29 = {
    "letter_a": path(LETTER_A),
    "letter_u": path(LETTER_U),
    "letter_g": path(LETTER_G),
}

THREE_CALENDAR_SHEETS_SHOWING_29_AUG = '''<?xml version="1.0" encoding="UTF-8" standalone="no"?>
<!-- Created with Inkscape (http://www.inkscape.org/) -->

<svg
   xmlns:dc="http://purl.org/dc/elements/1.1/"
   xmlns:cc="http://creativecommons.org/ns#"
   xmlns:rdf="http://www.w3.org/1999/02/22-rdf-syntax-ns#"
   xmlns:svg="http://www.w3.org/2000/svg"
   xmlns="http://www.w3.org/2000/svg"
   xmlns:sodipodi="http://sodipodi.sourceforge.net/DTD/sodipodi-0.dtd"
   xmlns:inkscape="http://www.inkscape.org/namespaces/inkscape"
   width="167.74675"
   height="167.06944"
   id="svg2"
   sodipodi:version="0.32"
   inkscape:version="0.91 r13725"
   version="1.0"
   sodipodi:docname="TKWeek_no_gradients.svg"
   inkscape:output_extension="org.inkscape.output.svg.inkscape"
   inkscape:export-filename="/Users/tommi/Kalenderblätter.png"
   inkscape:export-xdpi="28.01"
   inkscape:export-ydpi="28.01">
  <defs
     id="defs4">
    <inkscape:perspective
       sodipodi:type="inkscape:persp3d"
       inkscape:vp_x="0 : 526.18109 : 1"
       inkscape:vp_y="0 : 1000 : 0"
       inkscape:vp_z="744.09448 : 526.18109 : 1"
       inkscape:persp3d-origin="372.04724 : 350.78739 : 1"
       id="perspective10" />
  </defs>
  <sodipodi:namedview
     id="base"
     pagecolor="#ffffff"
     bordercolor="#666666"
     borderopacity="1.0"
     gridtolerance="10000"
     guidetolerance="10"
     objecttolerance="10"
     inkscape:pageopacity="0.0"
     inkscape:pageshadow="2"
     inkscape:zoom="2.8"
     inkscape:cx="45.497207"
     inkscape:cy="87.845471"
     inkscape:document-units="px"
     inkscape:current-layer="layer1"
     showgrid="false"
     inkscape:window-width="1536"
     inkscape:window-height="801"
     inkscape:window-x="-8"
     inkscape:window-y="-8"
     inkscape:window-maximized="1"
     fit-margin-top="0"
     fit-margin-left="0"
     fit-margin-right="0"
     fit-margin-bottom="0" />
  <metadata
     id="metadata7">
    <rdf:RDF>
      <cc:Work
         rdf:about="">
        <dc:format>image/svg+xml</dc:format>
        <dc:type
           rdf:resource="http://purl.org/dc/dcmitype/StillImage" />
        <dc:title></dc:title>
      </cc:Work>
    </rdf:RDF>
  </metadata>
  <g
     inkscape:label="Layer 1"
     inkscape:groupmode="layer"
     id="layer1"
     transform="translate(-0.97632684,-4.0892334)">
    <g
       id="g4227">
      <path
         inkscape:connector-curvature="0"
         style="opacity:1;fill:{paper};fill-opacity:1;stroke:{ink};stroke-width:1;stroke-linecap:butt;stroke-linejoin:miter;stroke-miterlimit:0;stroke-dasharray:none;stroke-dashoffset:0;stroke-opacity:1"
         d="{back_sheet}"
         id="path3418" />
      <path
         inkscape:connector-curvature="0"
         id="path3456"
         d="{middle_sheet}"
         style="opacity:1;fill:{paper};fill-opacity:1;stroke:{ink};stroke-width:1;stroke-linecap:butt;stroke-linejoin:miter;stroke-miterlimit:0;stroke-dasharray:none;stroke-dashoffset:0;stroke-opacity:1" />
      <path
         inkscape:connector-curvature="0"
         style="opacity:1;fill:{paper};fill-opacity:1;stroke:{ink};stroke-width:1;stroke-linecap:butt;stroke-linejoin:miter;stroke-miterlimit:0;stroke-dasharray:none;stroke-dashoffset:0;stroke-opacity:1"
         d="{front_sheet}"
         id="path3462" />
      <g
         id="text3464"
         style="font-style:normal;font-variant:normal;font-weight:normal;font-stretch:normal;font-size:56.00000381px;font-family:'Bitstream Vera Serif';-inkscape-font-specification:'Bitstream Vera Serif';fill:{ink};fill-opacity:1;stroke:none;stroke-width:1px;stroke-linecap:butt;stroke-linejoin:miter;stroke-opacity:1"
         transform="matrix(0.98026619,0.19768208,-0.19768208,0.98026619,0,0)">
        <path
           id="path4216"
           d="{digit_2}"
           inkscape:connector-curvature="0" />
        <path
           id="path4218"
           d="{digit_9}"
           inkscape:connector-curvature="0" />
      </g>
      <g
         id="text3468"
         style="font-style:normal;font-variant:normal;font-weight:normal;font-stretch:normal;font-size:32px;font-family:'Bitstream Vera Serif';-inkscape-font-specification:'Bitstream Vera Serif';fill:{ink};fill-opacity:1;stroke:none;stroke-width:1px;stroke-linecap:butt;stroke-linejoin:miter;stroke-opacity:1"
         transform="matrix(0.98026619,0.19768208,-0.19768208,0.98026619,0,0)">
        <path
           id="path4221"
           d="{letter_a}"
           inkscape:connector-curvature="0" />
        <path
           id="path4223"
           d="{letter_u}"
           inkscape:connector-curvature="0" />
        <path
           id="path4225"
           d="{letter_g}"
           inkscape:connector-curvature="0" />
      </g>
    </g>
  </g>
</svg>
'''.format(
    paper=WHITE,
    ink=BLACK,
    **THREE_EQUAL_SHEETS_TURNED_ABOUT_THE_SAME_CENTRE,
    **LARGE_29_ON_THE_FRONT_SHEET,
    **SMALLER_AUG_BELOW_THE_29,
)

SINGLE_BLACK_SHEET_WITH_29_AUG_CUT_OUT = '''<?xml version="1.0" encoding="UTF-8" standalone="no"?>
<!-- Created with Inkscape (http://www.inkscape.org/) -->

<svg
   width="108"
   height="108"
   id="svg2"
   sodipodi:version="0.32"
   inkscape:version="1.2.1 (9c6d41e410, 2022-07-14)"
   version="1.0"
   sodipodi:docname="TKWeek_monochrome.svg"
   inkscape:output_extension="org.inkscape.output.svg.inkscape"
   inkscape:export-filename="/Users/tommi/Kalenderblätter.png"
   inkscape:export-xdpi="28.01"
   inkscape:export-ydpi="28.01"
   xmlns:inkscape="http://www.inkscape.org/namespaces/inkscape"
   xmlns:sodipodi="http://sodipodi.sourceforge.net/DTD/sodipodi-0.dtd"
   xmlns="http://www.w3.org/2000/svg"
   xmlns:svg="http://www.w3.org/2000/svg"
   xmlns:rdf="http://www.w3.org/1999/02/22-rdf-syntax-ns#"
   xmlns:cc="http://creativecommons.org/ns#"
   xmlns:dc="http://purl.org/dc/elements/1.1/">
  <defs
     id="defs4" />
  <sodipodi:namedview
     id="base"
     pagecolor="#ffffff"
     bordercolor="#666666"
     borderopacity="1.0"
     gridtolerance="10000"
     guidetolerance="10"
     objecttolerance="10"
     inkscape:pageopacity="0.0"
     inkscape:pageshadow="2"
     inkscape:zoom="5.6"
     inkscape:cx="22.053571"
     inkscape:cy="48.125"
     inkscape:document-units="px"
     inkscape:current-layer="layer1"
     showgrid="false"
     inkscape:window-width="1920"
     inkscape:window-height="991"
     inkscape:window-x="-9"
     inkscape:window-y="-9"
     inkscape:window-maximized="1"
     fit-margin-top="0"
     fit-margin-left="0"
     fit-margin-right="0"
     fit-margin-bottom="0"
     inkscape:showpageshadow="2"
     inkscape:pagecheckerboard="0"
     inkscape:deskcolor="#d1d1d1"
     showborder="false" />
  <metadata
     id="metadata7">
    <rdf:RDF>
      <cc:Work
         rdf:about="">
        <dc:format>image/svg+xml</dc:format>
        <dc:type
           rdf:resource="http://purl.org/dc/dcmitype/StillImage" />
      </cc:Work>
    </rdf:RDF>
  </metadata>
  <g
     inkscape:label="Layer 1"
     inkscape:groupmode="layer"
     id="layer1"
     transform="translate(-0.97632684,-4.0892334)">
    <g
       id="path3462" />
    <g
       id="text3464"
       style="font-style:normal;font-variant:normal;font-weight:normal;font-stretch:normal;font-size:56px;font-family:'Bitstream Vera Serif';-inkscape-font-specification:'Bitstream Vera Serif';fill:#000000;fill-opacity:1;stroke:none;stroke-width:1px;stroke-linecap:butt;stroke-linejoin:miter;stroke-opacity:1"
       transform="matrix(0.29189297,0.05886361,-0.05886361,0.29189297,29.912307,32.149496)" />
    <g
       id="text3468"
       style="font-style:normal;font-variant:normal;font-weight:normal;font-stretch:normal;font-size:32px;font-family:'Bitstream Vera Serif';-inkscape-font-specification:'Bitstream Vera Serif';fill:#000000;fill-opacity:1;stroke:none;stroke-width:1px;stroke-linecap:butt;stroke-linejoin:miter;stroke-opacity:1"
       transform="matrix(0.29189297,0.05886361,-0.05886361,0.29189297,29.912307,32.149496)">
      <path
         id="path4225"
         d="{one_sheet_with_the_date_cut_out}" />
    </g>
  </g>
</svg>
'''.format(
    one_sheet_with_the_date_cut_out=path(DATE_CUT_OUT_OF_THE_SINGLE_SHEET + SINGLE_SHEET_TURNED_CLOCKWISE_BY_12_DEGREES),
)

SINGLE_WHITE_SHEET_WITHOUT_A_DATE = '''<vector android:height="24dp" android:viewportHeight="146.75555"
    android:viewportWidth="146.29152" android:width="24dp" xmlns:android="http://schemas.android.com/apk/res/android">
    <path android:fillAlpha="1" android:fillColor="#ffffff"
        android:pathData="%s"
        android:strokeAlpha="0.50196078" android:strokeColor="#00000000"
        android:strokeLineCap="butt" android:strokeLineJoin="miter" android:strokeWidth="1.01300001"/>
</vector>
''' % path(EMPTY_SHEET_TURNED_CLOCKWISE_BY_12_DEGREES, "")


def matrix(transform):
    if not transform:
        return UNCHANGED
    kind, values = re.fullmatch(r"(translate|matrix)\(([^)]*)\)", transform).groups()
    values = tuple(single_precision(float(value)) for value in values.split(","))
    return values if kind == "matrix" else (1, 0, 0, 1) + values


def combined(outer, inner):
    a, b, c, d, e, f = outer
    g, h, i, j, k, l = inner
    return a * g + c * h, b * g + d * h, a * i + c * j, b * i + d * j, a * k + c * l + e, b * k + d * l + f


def drawn_paths(element, placement=UNCHANGED, style=""):
    placement = combined(placement, matrix(element.get("transform")))
    style = style + ";" + element.get("style", "")
    if element.tag == SVG + "path":
        look = dict(entry.split(":", 1) for entry in style.split(";") if entry)
        stroke = TRANSPARENT if look["stroke"] == "none" else look["stroke"]
        yield element.get("d"), placement, look["fill"], stroke
    for child in element:
        yield from drawn_paths(child, placement, style)


def single_precision(value):
    return struct.unpack("f", struct.pack("f", value))[0]


def rounded(value, decimals):
    text = f"{value:.{decimals}f}".rstrip("0").rstrip(".")
    return "0" if text == "-0" else text


def segments(data):
    for command, numbers in re.findall(r"([A-Za-z])([^A-Za-z]*)", data):
        yield command, [single_precision(float(number)) for number in re.findall(r"-?[\d.]+", numbers)]


def corners(command, numbers, x, y):
    if command in "hv":
        return [(numbers[0], 0) if command == "h" else (0, numbers[0])]
    if command in "HV":
        return [(numbers[0], y) if command == "H" else (x, numbers[0])]
    return list(zip(numbers[::2], numbers[1::2]))


def placed_path(data, placement, decimals):
    a, b, c, d, e, f = placement
    x = y = start_x = start_y = 0
    written = ""

    def point(px, py, relative):
        dx, dy = (0, 0) if relative else (e, f)
        return ",".join(rounded(single_precision(value), decimals)
                        for value in (a * px + c * py + dx, b * px + d * py + dy))

    for command, numbers in segments(data):
        if command in "Zz":
            written += command
            x, y = start_x, start_y
            continue
        relative = command.islower()
        kept_relative = relative and not (command == "m" and written)
        texts = []
        for index, (px, py) in enumerate(corners(command, numbers, x, y)):
            absolute = (single_precision(px + x), single_precision(py + y)) if relative else (px, py)
            is_start = command in "Mm" and index == 0
            texts.append(point(px, py, True) if kept_relative and not is_start else point(*absolute, False))
            if (index + 1) % POINTS_PER_SEGMENT[command.upper()] == 0:
                x, y = absolute
            if is_start:
                start_x, start_y = absolute
        letter = {"h": "l", "v": "l", "H": "L", "V": "L"}.get(command, command)
        if command in "Mm":
            letter = "m" if kept_relative else "M"
            line = " l" if kept_relative else " L"
            written += letter + texts[0] + (line + " ".join(texts[1:]) if texts[1:] else "")
        else:
            written += letter + " ".join(texts)
    return written


def placed_drawing(drawing, decimals):
    return [(placed_path(data, placement, decimals), fill, stroke)
            for data, placement, fill, stroke in drawn_paths(ElementTree.fromstring(drawing.encode("utf-8")))]


def launcher_foreground():
    lines = [
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
        f'    android:width="{LAYER_SIZE}dp"',
        f'    android:height="{LAYER_SIZE}dp"',
        f'    android:viewportWidth="{LAYER_SIZE}"',
        f'    android:viewportHeight="{LAYER_SIZE}">',
        *drawing_in_a_group(LAYER_LEFT, LAYER_TOP),
        '</vector>',
    ]
    return "\n".join(lines) + "\n"


def drawing_in_a_group(left, top):
    lines = [
        f'  <group android:scaleX="{LAYER_SCALE}"',
        f'      android:scaleY="{LAYER_SCALE}"',
        f'      android:translateX="{left}"',
        f'      android:translateY="{top}">',
    ]
    for path, fill, stroke in placed_drawing(THREE_CALENDAR_SHEETS_SHOWING_29_AUG, 3):
        lines += [
            '    <path',
            f'        android:pathData="{path}"',
            '        android:strokeLineJoin="miter"',
            '        android:strokeWidth="1"',
            f'        android:fillColor="{fill}"',
            f'        android:strokeColor="{stroke}"',
            '        android:strokeLineCap="butt"/>',
        ]
    return lines + ['  </group>']


def tile(margin, size, rounding):
    straight = size - 2 * rounding
    corner = f"a{rounding},{rounding} 0 0 1 "
    return (f"M{margin + rounding:g},{margin:g}h{straight:g}{corner}{rounding},{rounding}v{straight:g}"
            f"{corner}-{rounding},{rounding}h-{straight:g}{corner}-{rounding},-{rounding}v-{straight:g}"
            f"{corner}{rounding},-{rounding}z")


def android_7_icon():
    size = TILE + 2 * TILE_MARGIN
    shift = TILE_MARGIN - LAYER_CROP
    lines = [
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
        f'    android:width="{ANDROID_7_DP}dp"',
        f'    android:height="{ANDROID_7_DP}dp"',
        f'    android:viewportWidth="{size:g}"',
        f'    android:viewportHeight="{size:g}">',
        '  <path',
        f'      android:pathData="{tile(TILE_MARGIN, TILE, TILE_ROUNDING)}"',
        f'      android:fillColor="{LIGHT_GREY_GROUND}"/>',
        *drawing_in_a_group(f"{LAYER_LEFT + shift:g}", f"{LAYER_TOP + shift:.6f}"),
        '</vector>',
    ]
    return "\n".join(lines) + "\n"


def icon_on_the_ground(size, drawing_width):
    scale = drawing_width / DRAWING_WIDTH
    left, top = (size - drawing_width) / 2, (size - DRAWING_HEIGHT * scale) / 2
    lines = [
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{size}" height="{size}" viewBox="0 0 {size} {size}">',
        f'  <rect width="{size}" height="{size}" fill="{LIGHT_GREY_GROUND}"/>',
        f'  <g transform="translate({left:g} {top:g}) scale({scale:.6f})">',
    ]
    for path, fill, stroke in placed_drawing(THREE_CALENDAR_SHEETS_SHOWING_29_AUG, 3):
        outline = "" if stroke == TRANSPARENT else f' stroke="{stroke}"'
        lines.append(f'    <path fill="{fill}"{outline} d="{path}"/>')
    return "\n".join(lines + ["  </g>", "</svg>"]) + "\n"


def about_icon():
    lines = [
        f'<vector android:height="24dp" android:viewportHeight="{DRAWING_HEIGHT}"',
        f'    android:viewportWidth="{DRAWING_WIDTH}" android:width="24dp" '
        'xmlns:android="http://schemas.android.com/apk/res/android">',
    ]
    for path, fill, stroke in placed_drawing(THREE_CALENDAR_SHEETS_SHOWING_29_AUG, 2):
        lines += [
            f'    <path android:fillAlpha="1" android:fillColor="{fill}"',
            f'        android:pathData="{path}"',
            f'        android:strokeAlpha="1" android:strokeColor="{stroke}"',
            '        android:strokeLineCap="butt" android:strokeLineJoin="miter" android:strokeWidth="1"/>',
        ]
    return "\n".join(lines + ['</vector>']) + "\n"


def themed_layer():
    [(path, _, _)] = placed_drawing(SINGLE_BLACK_SHEET_WITH_29_AUG_CUT_OUT, 2)
    return THEMED_LAYER % path


def write(root, path, content):
    target = os.path.join(root, path)
    os.makedirs(os.path.dirname(target), exist_ok=True)
    with open(target, "w", encoding="utf-8", newline="") as file:
        file.write(content)
    print("wrote " + path.replace(os.sep, "/"))


def write_store_icon(root):
    target = os.path.join(root, STORE_ICON)
    os.makedirs(os.path.dirname(target), exist_ok=True)
    with tempfile.TemporaryDirectory() as folder:
        source, rendered = os.path.join(folder, "icon.svg"), os.path.join(folder, "icon.png")
        with open(source, "w", encoding="utf-8", newline="") as file:
            file.write(icon_on_the_ground(STORE_SIZE, STORE_DRAWING_WIDTH))
        subprocess.run(["rsvg-convert", "-o", rendered, source], check=True)
        subprocess.run(["magick", rendered, "-strip", "PNG32:" + target], check=True)
    print("wrote " + STORE_ICON.replace(os.sep, "/"))


def write_icons(root):
    write(root, os.path.join(DRAWABLE, "ic_launcher_foreground.xml"), launcher_foreground())
    write(root, os.path.join(DRAWABLE, "ic_tkweek_monochrome.xml"), themed_layer())
    write(root, os.path.join(DRAWABLE, "ic_tkweek_no_gradients.xml"), about_icon())
    write(root, os.path.join(DRAWABLE, "ic_tkweek_one_sheet_no_gradients.xml"), SINGLE_WHITE_SHEET_WITHOUT_A_DATE)
    write(root, os.path.join(DRAWABLE, "custom_list_item.xml"), CUSTOM_LIST_ITEM)
    write(root, os.path.join(DRAWABLE, "list_activated_background.xml"), LIST_ACTIVATED_BACKGROUND)
    write(root, os.path.join(DRAWABLE, "rounded_background_bottom.xml"), ROUNDED_BACKGROUND_BOTTOM)
    write(root, os.path.join(DRAWABLE, "rounded_background_top.xml"), ROUNDED_BACKGROUND_TOP)
    write(root, os.path.join(DRAWABLE, "widget_background.xml"), WIDGET_BACKGROUND)
    write(root, os.path.join(RES, "mipmap-anydpi-v26", "ic_launcher.xml"), ADAPTIVE_ICON)
    write(root, os.path.join(RES, "mipmap-anydpi", "ic_launcher.xml"), android_7_icon())
    write(root, os.path.join(RES, "values", "ic_launcher_background.xml"), BACKGROUND)
    write(root, os.path.join("artwork", "app_icon.svg"), THREE_CALENDAR_SHEETS_SHOWING_29_AUG)
    write(root, os.path.join("artwork", "app_icon_monochrome.svg"), SINGLE_BLACK_SHEET_WITH_29_AUG_CUT_OUT)
    write(root, os.path.join(".idea", "icon.svg"), THREE_CALENDAR_SHEETS_SHOWING_29_AUG)
    write(root, os.path.join("docs", "favicon.svg"), icon_on_the_ground(FAVICON_SIZE, FAVICON_DRAWING_WIDTH))
    write_store_icon(root)


write_icons(sys.argv[1] if len(sys.argv) > 1 else ROOT)
