package com.showden.daemon.ui.icons

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.showden.daemon.R
import com.showden.daemon.ui.theme.DaemonTheme

/**
 * Renders an official Lucide vector drawable (24dp box, 1.5dp stroke, single ink tint).
 */
@Composable
fun DaemonIcon(
    iconKey: String,
    tint: Color = DaemonTheme.palette.ink,
    modifier: Modifier = Modifier.size(24.dp),
    contentDescription: String? = null
) {
    Icon(
        painter = painterResource(id = resolveLucideDrawable(iconKey)),
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier
    )
}

@DrawableRes
fun resolveLucideDrawable(iconKey: String): Int = when (iconKey.lowercase()) {
    // System
    "terminal" -> R.drawable.ic_lucide_terminal
    "power" -> R.drawable.ic_lucide_power
    "cpu" -> R.drawable.ic_lucide_cpu
    "microchip", "chip" -> R.drawable.ic_lucide_microchip
    "server" -> R.drawable.ic_lucide_server
    "code" -> R.drawable.ic_lucide_code
    "file_code" -> R.drawable.ic_lucide_file_code
    "bug" -> R.drawable.ic_lucide_bug
    "git_branch" -> R.drawable.ic_lucide_git_branch
    "database" -> R.drawable.ic_lucide_database
    "shield" -> R.drawable.ic_lucide_shield
    "shield_check" -> R.drawable.ic_lucide_shield_check
    "shield_alert" -> R.drawable.ic_lucide_shield_alert
    "lock" -> R.drawable.ic_lucide_lock
    "key_round", "key" -> R.drawable.ic_lucide_key_round
    "zap" -> R.drawable.ic_lucide_zap
    "radar" -> R.drawable.ic_lucide_radar
    "bot" -> R.drawable.ic_lucide_bot
    "hexagon" -> R.drawable.ic_lucide_hexagon
    "circle_dot", "circle" -> R.drawable.ic_lucide_circle_dot
    "command" -> R.drawable.ic_lucide_command
    "sliders_horizontal", "sliders" -> R.drawable.ic_lucide_sliders_horizontal
    "settings" -> R.drawable.ic_lucide_settings
    "wifi" -> R.drawable.ic_lucide_wifi
    "wifi_off" -> R.drawable.ic_lucide_wifi_off
    "bluetooth" -> R.drawable.ic_lucide_bluetooth
    "network" -> R.drawable.ic_lucide_network
    "hard_drive" -> R.drawable.ic_lucide_hard_drive
    "radio" -> R.drawable.ic_lucide_radio
    "braces" -> R.drawable.ic_lucide_braces
    "binary" -> R.drawable.ic_lucide_binary
    "hash" -> R.drawable.ic_lucide_hash
    "fingerprint" -> R.drawable.ic_lucide_fingerprint

    // Health & Quit
    "droplet" -> R.drawable.ic_lucide_droplet
    "glass_water" -> R.drawable.ic_lucide_glass_water
    "droplets" -> R.drawable.ic_lucide_droplets
    "heart" -> R.drawable.ic_lucide_heart
    "heart_pulse" -> R.drawable.ic_lucide_heart_pulse
    "heart_crack" -> R.drawable.ic_lucide_heart_crack
    "pill" -> R.drawable.ic_lucide_pill
    "stethoscope" -> R.drawable.ic_lucide_stethoscope
    "syringe" -> R.drawable.ic_lucide_syringe
    "thermometer" -> R.drawable.ic_lucide_thermometer
    "bandage" -> R.drawable.ic_lucide_bandage
    "apple" -> R.drawable.ic_lucide_apple
    "banana" -> R.drawable.ic_lucide_banana
    "cherry" -> R.drawable.ic_lucide_cherry
    "citrus" -> R.drawable.ic_lucide_citrus
    "salad" -> R.drawable.ic_lucide_salad
    "carrot" -> R.drawable.ic_lucide_carrot
    "egg" -> R.drawable.ic_lucide_egg
    "beef" -> R.drawable.ic_lucide_beef
    "fish" -> R.drawable.ic_lucide_fish
    "soup" -> R.drawable.ic_lucide_soup
    "sandwich" -> R.drawable.ic_lucide_sandwich
    "pizza" -> R.drawable.ic_lucide_pizza
    "cake_slice" -> R.drawable.ic_lucide_cake_slice
    "ice_cream_cone" -> R.drawable.ic_lucide_ice_cream_cone
    "cup_soda", "tea" -> R.drawable.ic_lucide_cup_soda
    "coffee" -> R.drawable.ic_lucide_coffee
    "eye" -> R.drawable.ic_lucide_eye
    "eye_off" -> R.drawable.ic_lucide_eye_off
    "scan_eye" -> R.drawable.ic_lucide_scan_eye
    "ear" -> R.drawable.ic_lucide_ear
    "tooth" -> R.drawable.ic_lucide_sparkles
    "bed" -> R.drawable.ic_lucide_bed
    "bed_double" -> R.drawable.ic_lucide_bed_double
    "bed_single" -> R.drawable.ic_lucide_bed_single
    "cigarette_off" -> R.drawable.ic_lucide_cigarette_off
    "wine_off" -> R.drawable.ic_lucide_wine_off
    "beer_off" -> R.drawable.ic_lucide_beer_off
    "candy_off" -> R.drawable.ic_lucide_candy_off
    "milk_off" -> R.drawable.ic_lucide_milk_off
    "wheat_off" -> R.drawable.ic_lucide_wheat_off
    "alarm_clock_off" -> R.drawable.ic_lucide_alarm_clock_off
    "utensils_crossed" -> R.drawable.ic_lucide_utensils_crossed

    // Fitness
    "activity", "run" -> R.drawable.ic_lucide_activity
    "footprints", "walk", "steps" -> R.drawable.ic_lucide_footprints
    "bike" -> R.drawable.ic_lucide_bike
    "waves", "swim" -> R.drawable.ic_lucide_waves
    "dumbbell" -> R.drawable.ic_lucide_dumbbell
    "stretch_horizontal", "stretch", "yoga" -> R.drawable.ic_lucide_stretch_horizontal
    "swords" -> R.drawable.ic_lucide_swords
    "mountain_snow" -> R.drawable.ic_lucide_mountain_snow
    "flame", "fire" -> R.drawable.ic_lucide_flame
    "trophy" -> R.drawable.ic_lucide_trophy
    "medal" -> R.drawable.ic_lucide_medal
    "timer", "stopwatch" -> R.drawable.ic_lucide_timer
    "watch" -> R.drawable.ic_lucide_watch
    "move_up", "jump", "climb" -> R.drawable.ic_lucide_move_up
    "target" -> R.drawable.ic_lucide_target
    "gauge", "whistle" -> R.drawable.ic_lucide_gauge
    "focus" -> R.drawable.ic_lucide_focus
    "battery_charging" -> R.drawable.ic_lucide_battery_charging
    "battery_full" -> R.drawable.ic_lucide_battery_full
    "zap_off" -> R.drawable.ic_lucide_zap_off

    // Mind
    "brain", "lungs" -> R.drawable.ic_lucide_brain
    "brain_circuit" -> R.drawable.ic_lucide_brain_circuit
    "flower_2", "lotus" -> R.drawable.ic_lucide_flower_2
    "wind" -> R.drawable.ic_lucide_wind
    "sparkles", "sparkle_clean" -> R.drawable.ic_lucide_sparkles
    "feather" -> R.drawable.ic_lucide_feather
    "notebook_pen", "journal" -> R.drawable.ic_lucide_notebook_pen
    "anchor" -> R.drawable.ic_lucide_anchor
    "compass" -> R.drawable.ic_lucide_compass
    "sun" -> R.drawable.ic_lucide_sun
    "sunrise" -> R.drawable.ic_lucide_sunrise
    "sunset" -> R.drawable.ic_lucide_sunset
    "moon" -> R.drawable.ic_lucide_moon
    "moon_star", "sleep_z" -> R.drawable.ic_lucide_moon_star
    "cloud_moon" -> R.drawable.ic_lucide_cloud_moon
    "infinity" -> R.drawable.ic_lucide_infinity
    "cloud_sun", "peace" -> R.drawable.ic_lucide_cloud_sun
    "smile" -> R.drawable.ic_lucide_smile
    "atom" -> R.drawable.ic_lucide_atom
    "clover" -> R.drawable.ic_lucide_clover
    "scale" -> R.drawable.ic_lucide_scale
    "bird" -> R.drawable.ic_lucide_bird
    "candle" -> R.drawable.ic_lucide_flame

    // Focus
    "hourglass" -> R.drawable.ic_lucide_hourglass
    "clock" -> R.drawable.ic_lucide_clock
    "alarm_clock" -> R.drawable.ic_lucide_alarm_clock
    "circle_check", "check_circle" -> R.drawable.ic_lucide_circle_check
    "square_check" -> R.drawable.ic_lucide_square_check
    "list_checks", "list" -> R.drawable.ic_lucide_list_checks
    "list_todo" -> R.drawable.ic_lucide_list_todo
    "clipboard_check" -> R.drawable.ic_lucide_clipboard_check
    "layers" -> R.drawable.ic_lucide_layers
    "workflow" -> R.drawable.ic_lucide_workflow
    "repeat" -> R.drawable.ic_lucide_repeat
    "circle_play", "play_circle" -> R.drawable.ic_lucide_circle_play
    "bell" -> R.drawable.ic_lucide_bell
    "bell_ring" -> R.drawable.ic_lucide_bell_ring
    "bell_off" -> R.drawable.ic_lucide_bell_off
    "phone_off" -> R.drawable.ic_lucide_phone_off
    "screen_share_off" -> R.drawable.ic_lucide_screen_share_off
    "inbox" -> R.drawable.ic_lucide_inbox
    "briefcase_business" -> R.drawable.ic_lucide_briefcase_business
    "briefcase" -> R.drawable.ic_lucide_briefcase
    "calendar" -> R.drawable.ic_lucide_calendar
    "calendar_check" -> R.drawable.ic_lucide_calendar_check
    "calendar_days" -> R.drawable.ic_lucide_calendar_days
    "calendar_range" -> R.drawable.ic_lucide_calendar_range
    "folder" -> R.drawable.ic_lucide_folder
    "file_text" -> R.drawable.ic_lucide_file_text
    "paperclip" -> R.drawable.ic_lucide_paperclip
    "pin" -> R.drawable.ic_lucide_pin
    "flag" -> R.drawable.ic_lucide_flag
    "rocket" -> R.drawable.ic_lucide_rocket
    "kanban" -> R.drawable.ic_lucide_kanban
    "ban" -> R.drawable.ic_lucide_ban

    // Study
    "book" -> R.drawable.ic_lucide_book
    "book_open" -> R.drawable.ic_lucide_book_open
    "library", "books" -> R.drawable.ic_lucide_library
    "bookmark" -> R.drawable.ic_lucide_bookmark
    "bookmark_check" -> R.drawable.ic_lucide_bookmark_check
    "graduation_cap", "grad_cap" -> R.drawable.ic_lucide_graduation_cap
    "pencil" -> R.drawable.ic_lucide_pencil
    "notebook", "flashcard" -> R.drawable.ic_lucide_notebook
    "globe" -> R.drawable.ic_lucide_globe
    "languages", "translate" -> R.drawable.ic_lucide_languages
    "sigma", "math" -> R.drawable.ic_lucide_sigma
    "ruler" -> R.drawable.ic_lucide_ruler
    "microscope" -> R.drawable.ic_lucide_microscope
    "flask_conical" -> R.drawable.ic_lucide_flask_conical
    "dna" -> R.drawable.ic_lucide_dna
    "telescope" -> R.drawable.ic_lucide_telescope
    "glasses" -> R.drawable.ic_lucide_glasses
    "lightbulb" -> R.drawable.ic_lucide_lightbulb
    "puzzle" -> R.drawable.ic_lucide_puzzle
    "keyboard" -> R.drawable.ic_lucide_keyboard
    "scroll_text", "scroll" -> R.drawable.ic_lucide_scroll_text
    "award" -> R.drawable.ic_lucide_award

    // Home
    "house", "home" -> R.drawable.ic_lucide_house
    "brush_cleaning", "broom" -> R.drawable.ic_lucide_brush_cleaning
    "washing_machine", "laundry" -> R.drawable.ic_lucide_washing_machine
    "utensils", "dishes" -> R.drawable.ic_lucide_utensils
    "trash" -> R.drawable.ic_lucide_trash
    "sprout", "plant_pot", "seedling" -> R.drawable.ic_lucide_sprout
    "dog" -> R.drawable.ic_lucide_dog
    "cat" -> R.drawable.ic_lucide_cat
    "chef_hat", "cook" -> R.drawable.ic_lucide_chef_hat
    "shopping_cart", "groceries" -> R.drawable.ic_lucide_shopping_cart
    "shopping_bag" -> R.drawable.ic_lucide_shopping_bag
    "package" -> R.drawable.ic_lucide_package
    "box", "cube" -> R.drawable.ic_lucide_box
    "wrench" -> R.drawable.ic_lucide_wrench
    "hammer" -> R.drawable.ic_lucide_hammer
    "lamp_desk", "lamp" -> R.drawable.ic_lucide_lamp_desk
    "armchair" -> R.drawable.ic_lucide_armchair
    "sofa" -> R.drawable.ic_lucide_sofa
    "door_closed", "door" -> R.drawable.ic_lucide_door_closed
    "bath" -> R.drawable.ic_lucide_bath
    "cookie" -> R.drawable.ic_lucide_cookie
    "shirt" -> R.drawable.ic_lucide_shirt
    "scissors" -> R.drawable.ic_lucide_scissors
    "umbrella" -> R.drawable.ic_lucide_umbrella
    "car" -> R.drawable.ic_lucide_car
    "plane" -> R.drawable.ic_lucide_plane

    // Money
    "wallet" -> R.drawable.ic_lucide_wallet
    "piggy_bank", "piggy" -> R.drawable.ic_lucide_piggy_bank
    "coins" -> R.drawable.ic_lucide_coins
    "banknote" -> R.drawable.ic_lucide_banknote
    "trending_up", "chart_up" -> R.drawable.ic_lucide_trending_up
    "chart_candlestick" -> R.drawable.ic_lucide_chart_candlestick
    "chart_bar" -> R.drawable.ic_lucide_chart_bar
    "receipt" -> R.drawable.ic_lucide_receipt
    "credit_card", "card_off" -> R.drawable.ic_lucide_credit_card
    "landmark", "bank" -> R.drawable.ic_lucide_landmark
    "percent" -> R.drawable.ic_lucide_percent
    "tag" -> R.drawable.ic_lucide_tag
    "gem", "diamond" -> R.drawable.ic_lucide_gem
    "calculator", "calc" -> R.drawable.ic_lucide_calculator
    "crown" -> R.drawable.ic_lucide_crown

    // Creative & Social
    "palette" -> R.drawable.ic_lucide_palette
    "brush" -> R.drawable.ic_lucide_brush
    "pen_tool", "pen_nib" -> R.drawable.ic_lucide_pen_tool
    "camera" -> R.drawable.ic_lucide_camera
    "music" -> R.drawable.ic_lucide_music
    "disc_3" -> R.drawable.ic_lucide_disc_3
    "guitar" -> R.drawable.ic_lucide_guitar
    "mic" -> R.drawable.ic_lucide_mic
    "headphones" -> R.drawable.ic_lucide_headphones
    "headset" -> R.drawable.ic_lucide_headset
    "film" -> R.drawable.ic_lucide_film
    "type" -> R.drawable.ic_lucide_type
    "origami" -> R.drawable.ic_lucide_origami
    "wand_sparkles", "wand" -> R.drawable.ic_lucide_wand_sparkles
    "grid_3x3", "grid" -> R.drawable.ic_lucide_grid_3x3
    "gallery_horizontal_end" -> R.drawable.ic_lucide_gallery_horizontal_end
    "message_circle", "chat" -> R.drawable.ic_lucide_message_circle
    "mail" -> R.drawable.ic_lucide_mail
    "send" -> R.drawable.ic_lucide_send
    "users" -> R.drawable.ic_lucide_users
    "heart_handshake" -> R.drawable.ic_lucide_heart_handshake
    "gift" -> R.drawable.ic_lucide_gift
    "phone_call" -> R.drawable.ic_lucide_phone_call
    "share_2" -> R.drawable.ic_lucide_share_2

    // Nature & Devices
    "tree_pine", "tree" -> R.drawable.ic_lucide_tree_pine
    "trees" -> R.drawable.ic_lucide_trees
    "leaf" -> R.drawable.ic_lucide_leaf
    "flower" -> R.drawable.ic_lucide_flower
    "mountain" -> R.drawable.ic_lucide_mountain
    "cloud" -> R.drawable.ic_lucide_cloud
    "cloud_rain", "rain" -> R.drawable.ic_lucide_cloud_rain
    "snowflake", "snow" -> R.drawable.ic_lucide_snowflake
    "star" -> R.drawable.ic_lucide_star
    "orbit", "galaxy" -> R.drawable.ic_lucide_orbit
    "newspaper" -> R.drawable.ic_lucide_newspaper
    "monitor" -> R.drawable.ic_lucide_monitor
    "laptop" -> R.drawable.ic_lucide_laptop
    "tablet" -> R.drawable.ic_lucide_tablet
    "smartphone" -> R.drawable.ic_lucide_smartphone
    "tv" -> R.drawable.ic_lucide_tv
    "gamepad_2" -> R.drawable.ic_lucide_gamepad_2

    // UI Controls
    "plus" -> R.drawable.ic_lucide_plus
    "x" -> R.drawable.ic_lucide_x
    "circle_x" -> R.drawable.ic_lucide_circle_x
    "check" -> R.drawable.ic_lucide_check
    "chevron_left" -> R.drawable.ic_lucide_chevron_left
    "chevron_right" -> R.drawable.ic_lucide_chevron_right
    "chevron_up" -> R.drawable.ic_lucide_chevron_up
    "chevron_down" -> R.drawable.ic_lucide_chevron_down
    "arrow_up" -> R.drawable.ic_lucide_arrow_up
    "arrow_down" -> R.drawable.ic_lucide_arrow_down
    "arrow_left" -> R.drawable.ic_lucide_arrow_left
    "arrow_right" -> R.drawable.ic_lucide_arrow_right
    "search" -> R.drawable.ic_lucide_search
    "ellipsis_vertical" -> R.drawable.ic_lucide_ellipsis_vertical
    "menu" -> R.drawable.ic_lucide_menu
    "volume_2" -> R.drawable.ic_lucide_volume_2
    "vibrate" -> R.drawable.ic_lucide_vibrate
    "rotate_ccw" -> R.drawable.ic_lucide_rotate_ccw
    "undo_2" -> R.drawable.ic_lucide_undo_2
    "folder_plus" -> R.drawable.ic_lucide_folder_plus
    "download" -> R.drawable.ic_lucide_download
    "upload" -> R.drawable.ic_lucide_upload
    "archive" -> R.drawable.ic_lucide_archive
    "info" -> R.drawable.ic_lucide_info
    "pause" -> R.drawable.ic_lucide_pause
    "play" -> R.drawable.ic_lucide_play
    "circle_pause" -> R.drawable.ic_lucide_circle_pause
    "skip_forward" -> R.drawable.ic_lucide_skip_forward
    "square_pen" -> R.drawable.ic_lucide_square_pen
    "square" -> R.drawable.ic_lucide_square
    "copy" -> R.drawable.ic_lucide_copy
    "refresh_cw" -> R.drawable.ic_lucide_refresh_cw

    else -> R.drawable.ic_lucide_terminal
}
