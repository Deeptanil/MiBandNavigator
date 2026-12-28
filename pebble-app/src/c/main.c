#include <pebble.h>
#include <string.h>

static Window *s_window;
static TextLayer *s_action_layer;
static Layer *s_arrow_layer;
static TextLayer *s_dist_layer;
static TextLayer *s_meta_layer;

static bool s_active = false;
static char s_action[20] = "NAVIGATOR";
static char s_direction[24] = "STRAIGHT";
static char s_roundabout_dir[24] = "";
static int s_exit_number = 0;
static char s_distance[16] = "Waiting...";
static char s_meta[48] = "Start Google Maps";

static void draw_thick_line(GContext *ctx, GPoint p1, GPoint p2, uint8_t width) {
  graphics_context_set_stroke_width(ctx, width);
  graphics_draw_line(ctx, p1, p2);
}

static void draw_head(GContext *ctx, GPoint tip, int dx, int dy, int len, uint8_t width) {
  // Perpendicular vector (-dy, dx) for clean 45-degree arrowhead wings
  GPoint left = GPoint(tip.x - dx * len - dy * (len / 2), tip.y - dy * len + dx * (len / 2));
  GPoint right = GPoint(tip.x - dx * len + dy * (len / 2), tip.y - dy * len - dx * (len / 2));
  draw_thick_line(ctx, tip, left, width);
  draw_thick_line(ctx, tip, right, width);
}

static void arrow_update_proc(Layer *layer, GContext *ctx) {
  if (!s_active) return;
  GRect b = layer_get_bounds(layer);
  int cx = b.size.w / 2;
  int cy = b.size.h / 2;
  int sz = (b.size.w < b.size.h ? b.size.w : b.size.h);
  int pad = sz / 6;
  uint8_t w = (uint8_t)(sz / 10 > 4 ? sz / 10 : 4);
  int head = sz / 4;

#ifdef PBL_COLOR
  graphics_context_set_stroke_color(ctx, GColorWhite);
  graphics_context_set_text_color(ctx, GColorCyan);
#else
  graphics_context_set_stroke_color(ctx, GColorWhite);
  graphics_context_set_text_color(ctx, GColorWhite);
#endif

  if (strcmp(s_direction, "ROUNDABOUT") == 0) {
    int r = sz / 4;
    draw_thick_line(ctx, GPoint(cx, b.size.h - pad / 2), GPoint(cx, cy + r), w - 1);
    graphics_context_set_stroke_width(ctx, w - 1);
    graphics_draw_circle(ctx, GPoint(cx, cy), r);

#ifdef PBL_COLOR
    graphics_context_set_stroke_color(ctx, GColorCyan);
#endif
    int dx = 0, dy = -1;
    if (strcmp(s_roundabout_dir, "TURN_LEFT") == 0 || strcmp(s_roundabout_dir, "KEEP_LEFT") == 0) { dx = -1; dy = 0; }
    else if (strcmp(s_roundabout_dir, "TURN_RIGHT") == 0 || strcmp(s_roundabout_dir, "KEEP_RIGHT") == 0) { dx = 1; dy = 0; }
    else if (strcmp(s_roundabout_dir, "SLIGHT_LEFT") == 0) { dx = -1; dy = -1; }
    else if (strcmp(s_roundabout_dir, "SLIGHT_RIGHT") == 0) { dx = 1; dy = -1; }
    else if (strcmp(s_roundabout_dir, "SHARP_LEFT") == 0) { dx = -1; dy = 1; }
    else if (strcmp(s_roundabout_dir, "SHARP_RIGHT") == 0) { dx = 1; dy = 1; }

    GPoint start = GPoint(cx + dx * r, cy + dy * r);
    GPoint end = GPoint(cx + dx * (r + sz / 5), cy + dy * (r + sz / 5));
    draw_thick_line(ctx, start, end, w);
    draw_head(ctx, end, dx, dy, head * 3 / 4, w);

    if (s_exit_number > 0) {
      char buf[4];
      snprintf(buf, sizeof(buf), "%d", s_exit_number);
      graphics_draw_text(
        ctx, buf, fonts_get_system_font(FONT_KEY_GOTHIC_24_BOLD),
        GRect(cx - 16, cy - 15, 32, 30), GTextOverflowModeClip, GTextAlignmentCenter, NULL
      );
    }
    return;
  }

  if (strcmp(s_direction, "TURN_LEFT") == 0 || strcmp(s_direction, "KEEP_LEFT") == 0 || strcmp(s_direction, "RAMP_LEFT") == 0) {
    draw_thick_line(ctx, GPoint(cx + sz / 8, b.size.h - pad), GPoint(cx + sz / 8, cy), w);
    draw_thick_line(ctx, GPoint(cx + sz / 8, cy), GPoint(pad, cy), w);
    draw_head(ctx, GPoint(pad, cy), -1, 0, head, w);
  } else if (strcmp(s_direction, "TURN_RIGHT") == 0 || strcmp(s_direction, "KEEP_RIGHT") == 0 || strcmp(s_direction, "RAMP_RIGHT") == 0) {
    draw_thick_line(ctx, GPoint(cx - sz / 8, b.size.h - pad), GPoint(cx - sz / 8, cy), w);
    draw_thick_line(ctx, GPoint(cx - sz / 8, cy), GPoint(b.size.w - pad, cy), w);
    draw_head(ctx, GPoint(b.size.w - pad, cy), 1, 0, head, w);
  } else if (strcmp(s_direction, "SLIGHT_LEFT") == 0) {
    draw_thick_line(ctx, GPoint(cx + sz / 10, b.size.h - pad), GPoint(cx + sz / 10, cy + sz / 12), w);
    draw_thick_line(ctx, GPoint(cx + sz / 10, cy + sz / 12), GPoint(pad, pad), w);
    draw_head(ctx, GPoint(pad, pad), -1, -1, head * 3 / 4, w);
  } else if (strcmp(s_direction, "SLIGHT_RIGHT") == 0) {
    draw_thick_line(ctx, GPoint(cx - sz / 10, b.size.h - pad), GPoint(cx - sz / 10, cy + sz / 12), w);
    draw_thick_line(ctx, GPoint(cx - sz / 10, cy + sz / 12), GPoint(b.size.w - pad, pad), w);
    draw_head(ctx, GPoint(b.size.w - pad, pad), 1, -1, head * 3 / 4, w);
  } else if (strcmp(s_direction, "SHARP_LEFT") == 0) {
    draw_thick_line(ctx, GPoint(cx + sz / 6, b.size.h - pad), GPoint(cx + sz / 6, pad + sz / 8), w);
    draw_thick_line(ctx, GPoint(cx + sz / 6, pad + sz / 8), GPoint(pad, b.size.h - pad), w);
    draw_head(ctx, GPoint(pad, b.size.h - pad), -1, 1, head * 3 / 4, w);
  } else if (strcmp(s_direction, "SHARP_RIGHT") == 0) {
    draw_thick_line(ctx, GPoint(cx - sz / 6, b.size.h - pad), GPoint(cx - sz / 6, pad + sz / 8), w);
    draw_thick_line(ctx, GPoint(cx - sz / 6, pad + sz / 8), GPoint(b.size.w - pad, b.size.h - pad), w);
    draw_head(ctx, GPoint(b.size.w - pad, b.size.h - pad), 1, 1, head * 3 / 4, w);
  } else if (strcmp(s_direction, "U_TURN") == 0 || strcmp(s_direction, "U_TURN_LEFT") == 0) {
    draw_thick_line(ctx, GPoint(cx + sz / 6, b.size.h - pad), GPoint(cx + sz / 6, pad), w);
    draw_thick_line(ctx, GPoint(cx + sz / 6, pad), GPoint(cx - sz / 6, pad), w);
    draw_thick_line(ctx, GPoint(cx - sz / 6, pad), GPoint(cx - sz / 6, cy + sz / 6), w);
    draw_head(ctx, GPoint(cx - sz / 6, cy + sz / 6), 0, 1, head * 3 / 4, w);
  } else if (strcmp(s_direction, "U_TURN_RIGHT") == 0) {
    draw_thick_line(ctx, GPoint(cx - sz / 6, b.size.h - pad), GPoint(cx - sz / 6, pad), w);
    draw_thick_line(ctx, GPoint(cx - sz / 6, pad), GPoint(cx + sz / 6, pad), w);
    draw_thick_line(ctx, GPoint(cx + sz / 6, pad), GPoint(cx + sz / 6, cy + sz / 6), w);
    draw_head(ctx, GPoint(cx + sz / 6, cy + sz / 6), 0, 1, head * 3 / 4, w);
  } else if (strncmp(s_direction, "ARRIVE", 6) == 0) {
    graphics_context_set_stroke_width(ctx, w);
    graphics_draw_circle(ctx, GPoint(cx, cy - sz / 10), sz / 5);
    draw_thick_line(ctx, GPoint(cx, cy + sz / 10), GPoint(cx, b.size.h - pad), w);
  } else {
    draw_thick_line(ctx, GPoint(cx, b.size.h - pad), GPoint(cx, pad), w);
    draw_head(ctx, GPoint(cx, pad), 0, -1, head, w);
  }
}

static void inbox_received_callback(DictionaryIterator *iter, void *context) {
  Tuple *active_t = dict_find(iter, MESSAGE_KEY_KEY_ACTIVE);
  Tuple *action_t = dict_find(iter, MESSAGE_KEY_KEY_ACTION);
  Tuple *dir_t = dict_find(iter, MESSAGE_KEY_KEY_DIRECTION);
  Tuple *rnd_t = dict_find(iter, MESSAGE_KEY_KEY_ROUNDABOUT_DIR);
  Tuple *exit_t = dict_find(iter, MESSAGE_KEY_KEY_EXIT_NUMBER);
  Tuple *dist_t = dict_find(iter, MESSAGE_KEY_KEY_DISTANCE);
  Tuple *eta_t = dict_find(iter, MESSAGE_KEY_KEY_ETA);
  Tuple *road_t = dict_find(iter, MESSAGE_KEY_KEY_ROAD);
  Tuple *alert_t = dict_find(iter, MESSAGE_KEY_KEY_ALERT);

  s_active = active_t && active_t->value->int32 != 0;
  if (!s_active) {
    snprintf(s_action, sizeof(s_action), "NAVIGATOR");
    snprintf(s_distance, sizeof(s_distance), "Waiting...");
    snprintf(s_meta, sizeof(s_meta), "Start Google Maps");
  } else {
    if (action_t) snprintf(s_action, sizeof(s_action), "%s", action_t->value->cstring);
    if (dir_t) snprintf(s_direction, sizeof(s_direction), "%s", dir_t->value->cstring);
    if (rnd_t) snprintf(s_roundabout_dir, sizeof(s_roundabout_dir), "%s", rnd_t->value->cstring);
    s_exit_number = exit_t ? (int)exit_t->value->int32 : 0;
    if (dist_t) snprintf(s_distance, sizeof(s_distance), "%s", dist_t->value->cstring);
    const char *eta_str = eta_t ? eta_t->value->cstring : "";
    const char *road_str = road_t ? road_t->value->cstring : "";
    if (strlen(eta_str) > 0 && strlen(road_str) > 0) {
      snprintf(s_meta, sizeof(s_meta), "%s | %s", eta_str, road_str);
    } else if (strlen(road_str) > 0) {
      snprintf(s_meta, sizeof(s_meta), "%s", road_str);
    } else {
      snprintf(s_meta, sizeof(s_meta), "%s", eta_str);
    }
    if (alert_t && alert_t->value->int32 > 0) {
      if (alert_t->value->int32 >= 3) vibes_double_pulse();
      else vibes_short_pulse();
    }
  }

  text_layer_set_text(s_action_layer, s_action);
  text_layer_set_text(s_dist_layer, s_distance);
  text_layer_set_text(s_meta_layer, s_meta);
  layer_mark_dirty(s_arrow_layer);
}

static void window_load(Window *window) {
  Layer *root = window_get_root_layer(window);
  GRect bounds = layer_get_bounds(root);
  int top_pad = PBL_IF_ROUND_ELSE(18, 6);
  int side_pad = PBL_IF_ROUND_ELSE(18, 6);
  int cw = bounds.size.w - side_pad * 2;
  int arrow_h = bounds.size.h / 2 - 10;

  s_action_layer = text_layer_create(GRect(side_pad, top_pad, cw, 24));
  text_layer_set_background_color(s_action_layer, GColorClear);
  text_layer_set_text_color(s_action_layer, PBL_IF_COLOR_ELSE(GColorCyan, GColorWhite));
  text_layer_set_font(s_action_layer, fonts_get_system_font(FONT_KEY_GOTHIC_18_BOLD));
  text_layer_set_text_alignment(s_action_layer, GTextAlignmentCenter);
  text_layer_set_text(s_action_layer, s_action);
  layer_add_child(root, text_layer_get_layer(s_action_layer));

  s_arrow_layer = layer_create(GRect(side_pad, top_pad + 24, cw, arrow_h));
  layer_set_update_proc(s_arrow_layer, arrow_update_proc);
  layer_add_child(root, s_arrow_layer);

  int dist_y = top_pad + 24 + arrow_h;
  s_dist_layer = text_layer_create(GRect(side_pad, dist_y, cw, 30));
  text_layer_set_background_color(s_dist_layer, GColorClear);
  text_layer_set_text_color(s_dist_layer, GColorWhite);
  text_layer_set_font(s_dist_layer, fonts_get_system_font(FONT_KEY_GOTHIC_24_BOLD));
  text_layer_set_text_alignment(s_dist_layer, GTextAlignmentCenter);
  text_layer_set_text(s_dist_layer, s_distance);
  layer_add_child(root, text_layer_get_layer(s_dist_layer));

  s_meta_layer = text_layer_create(GRect(side_pad, dist_y + 28, cw, 36));
  text_layer_set_background_color(s_meta_layer, GColorClear);
  text_layer_set_text_color(s_meta_layer, PBL_IF_COLOR_ELSE(GColorLightGray, GColorWhite));
  text_layer_set_font(s_meta_layer, fonts_get_system_font(FONT_KEY_GOTHIC_14));
  text_layer_set_text_alignment(s_meta_layer, GTextAlignmentCenter);
  text_layer_set_text(s_meta_layer, s_meta);
  layer_add_child(root, text_layer_get_layer(s_meta_layer));
}

static void window_unload(Window *window) {
  text_layer_destroy(s_action_layer);
  layer_destroy(s_arrow_layer);
  text_layer_destroy(s_dist_layer);
  text_layer_destroy(s_meta_layer);
}

static void init(void) {
  s_window = window_create();
  window_set_background_color(s_window, GColorBlack);
  window_set_window_handlers(s_window, (WindowHandlers){
    .load = window_load,
    .unload = window_unload
  });
  window_stack_push(s_window, true);

  app_message_register_inbox_received(inbox_received_callback);
  app_message_open(256, 64);
}

static void deinit(void) {
  window_destroy(s_window);
}

int main(void) {
  init();
  app_event_loop();
  deinit();
}
