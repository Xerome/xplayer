xplayer = {}
function xplayer.show_text(text)
    mp.set_property("user-data/xplayer/show_text", text)
end
function xplayer.hide_ui()
    mp.set_property("user-data/xplayer/toggle_ui", "hide")
end
function xplayer.show_ui()
    mp.set_property("user-data/xplayer/toggle_ui", "show")
end
function xplayer.toggle_ui()
    mp.set_property("user-data/xplayer/toggle_ui", "toggle")
end
function xplayer.show_subtitle_settings()
   mp.set_property("user-data/xplayer/show_panel", "subtitle_settings")
end
function xplayer.show_subtitle_delay()
    mp.set_property("user-data/xplayer/show_panel", "subtitle_delay")
end
function xplayer.show_audio_delay()
    mp.set_property("user-data/xplayer/show_panel", "audio_delay")
end
function xplayer.show_video_filters()
    mp.set_property("user-data/xplayer/show_panel", "video_filters")
end
function xplayer.set_button_title(text)
   mp.set_property("user-data/xplayer/set_button_title", text)
end
function xplayer.reset_button_title(text)
    mp.set_property("user-data/xplayer/reset_button_title", "unused")
end
function xplayer.show_button()
    mp.set_property("user-data/xplayer/toggle_button", "show")
end
function xplayer.hide_button()
    mp.set_property("user-data/xplayer/toggle_button", "hide")
end
function xplayer.toggle_button()
    mp.set_property("user-data/xplayer/toggle_button", "toggle")
end
function xplayer.seek_by(value)
    mp.set_property("user-data/xplayer/seek_by", value)
end
function xplayer.seek_to(value)
    mp.set_property("user-data/xplayer/seek_to", value)
end
function xplayer.seek_by_with_text(value, text)
    mp.set_property("user-data/xplayer/seek_by_with_text", value .. "|" .. text)
end
function xplayer.seek_to_with_text(value, text)
    mp.set_property("user-data/xplayer/seek_to_with_text", value .. "|" .. text)
end
function xplayer.show_software_keyboard()
    mp.set_property("user-data/xplayer/software_keyboard", "show")
end
function xplayer.hide_software_keyboard()
    mp.set_property("user-data/xplayer/software_keyboard", "hide")
end
function xplayer.toggle_software_keyboard()
    mp.set_property("user-data/xplayer/software_keyboard", "toggle")
end
return xplayer
