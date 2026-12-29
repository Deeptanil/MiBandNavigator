using Toybox.Application;
using Toybox.Communications;
using Toybox.Graphics;
using Toybox.WatchUi;

class WristNavApp extends Application.AppBase {
    var view;

    function initialize() {
        AppBase.initialize();
    }

    function getInitialView() {
        view = new WristNavView();
        Communications.registerForPhoneAppMessages(method(:onPhoneMessage));
        return [ view ];
    }

    function onPhoneMessage(msg) {
        if (msg != null && msg.data != null && view != null) {
            view.updateNav(msg.data);
            WatchUi.requestUpdate();
        }
    }
}

class WristNavView extends WatchUi.View {
    var titleText = "WRIST NAV";
    var distText = "WAITING";
    var subText = "Start Maps";

    function initialize() {
        View.initialize();
    }

    function updateNav(data) {
        if (data.hasKey("action")) { titleText = data["action"].toString(); }
        if (data.hasKey("distance")) { distText = data["distance"].toString(); }
        if (data.hasKey("road")) { subText = data["road"].toString(); }
    }

    function onUpdate(dc) {
        dc.setColor(Graphics.COLOR_BLACK, Graphics.COLOR_BLACK);
        dc.clear();
        var cx = dc.getWidth() / 2;
        var cy = dc.getHeight() / 2;

        dc.setColor(Graphics.COLOR_BLUE, Graphics.COLOR_TRANSPARENT);
        dc.drawText(cx, cy - 48, Graphics.FONT_SMALL, titleText, Graphics.TEXT_JUSTIFY_CENTER);

        dc.setColor(Graphics.COLOR_WHITE, Graphics.COLOR_TRANSPARENT);
        dc.drawText(cx, cy - 10, Graphics.FONT_LARGE, distText, Graphics.TEXT_JUSTIFY_CENTER);

        dc.setColor(Graphics.COLOR_LT_GRAY, Graphics.COLOR_TRANSPARENT);
        dc.drawText(cx, cy + 36, Graphics.FONT_TINY, subText, Graphics.TEXT_JUSTIFY_CENTER);
    }
}
