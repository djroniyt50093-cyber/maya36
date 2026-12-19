package app.maya;

import android.accessibilityservice.AccessibilityService;
import android.os.Build;
import android.os.Bundle;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.List;

public class MayaAccess extends AccessibilityService {
    static volatile MayaAccess I;

    @Override protected void onServiceConnected() { I = this; }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) { }
    @Override public void onInterrupt() { }
    @Override public boolean onUnbind(android.content.Intent i) { I = null; return super.onUnbind(i); }

    static String readScreen() {
        MayaAccess s = I;
        if (s == null) return "ERR Accessibility চালু নেই";
        AccessibilityNodeInfo r = s.getRootInActiveWindow();
        if (r == null) return "ERR স্ক্রিন পড়া যায়নি";
        StringBuilder sb = new StringBuilder();
        walk(r, sb, new int[]{0});
        return sb.length() > 3000 ? sb.substring(0, 3000) : sb.toString();
    }

    private static void walk(AccessibilityNodeInfo n, StringBuilder sb, int[] cnt) {
        if (n == null || cnt[0] > 160) return;
        CharSequence t = n.getText() != null ? n.getText() : n.getContentDescription();
        if (t != null && t.length() > 0 && n.isVisibleToUser()) {
            cnt[0]++;
            sb.append(n.isClickable() ? "[বাটন] " : n.isEditable() ? "[ইনপুট] " : "").append(t).append('\n');
        }
        for (int k = 0; k < n.getChildCount(); k++) walk(n.getChild(k), sb, cnt);
    }

    static String scroll(boolean down) {
        MayaAccess s = I;
        if (s == null) return "ERR Accessibility চালু নেই";
        AccessibilityNodeInfo sc = find(s.getRootInActiveWindow(), 0);
        if (sc == null) return "ERR স্ক্রল করার জায়গা পাইনি";
        return sc.performAction(down ? AccessibilityNodeInfo.ACTION_SCROLL_FORWARD : AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) ? "ok" : "fail";
    }

    static String click(String text) {
        MayaAccess s = I;
        if (s == null) return "ERR Accessibility চালু নেই";
        AccessibilityNodeInfo r = s.getRootInActiveWindow();
        if (r == null) return "ERR স্ক্রিন পাইনি";
        for (String alt : text.split("\\|")) {
            List<AccessibilityNodeInfo> l = r.findAccessibilityNodeInfosByText(alt.trim());
            for (AccessibilityNodeInfo n : l) {
                AccessibilityNodeInfo c = clickable(n);
                if (c != null && c.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return "ok: " + alt.trim();
            }
        }
        return "ERR বাটন পাইনি: " + text;
    }

    static String type(String text) {
        MayaAccess s = I;
        if (s == null) return "ERR Accessibility চালু নেই";
        AccessibilityNodeInfo r = s.getRootInActiveWindow();
        AccessibilityNodeInfo f = r == null ? null : r.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (f == null && r != null) f = find(r, 1);
        if (f == null && r != null) {
            for (String sn : new String[]{"Search", "সার্চ"}) {
                for (AccessibilityNodeInfo n : r.findAccessibilityNodeInfosByText(sn)) {
                    AccessibilityNodeInfo c = clickable(n);
                    if (c != null && c.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                        try { Thread.sleep(900); } catch (InterruptedException ie) { }
                        break;
                    }
                }
            }
            r = s.getRootInActiveWindow();
            if (r != null) f = find(r, 1);
        }
        if (f == null) return "ERR টাইপের ঘর পাইনি";
        Bundle b = new Bundle();
        b.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text);
        return f.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, b) ? "ok" : "fail";
    }

    static String enter() {
        MayaAccess s = I;
        if (s == null) return "ERR Accessibility চালু নেই";
        AccessibilityNodeInfo r = s.getRootInActiveWindow();
        AccessibilityNodeInfo f = r == null ? null : r.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (f == null) return "ERR ফোকাস করা ঘর নেই";
        if (Build.VERSION.SDK_INT >= 30) {
            return f.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.getId()) ? "ok" : "fail";
        }
        return "fail";
    }

    static String global(int action) {
        MayaAccess s = I;
        if (s == null) return "ERR Accessibility চালু নেই";
        return s.performGlobalAction(action) ? "ok" : "fail";
    }

    private static AccessibilityNodeInfo find(AccessibilityNodeInfo n, int mode) {
        if (n == null) return null;
        if (mode == 0 ? n.isScrollable() : n.isEditable()) return n;
        for (int k = 0; k < n.getChildCount(); k++) {
            AccessibilityNodeInfo f = find(n.getChild(k), mode);
            if (f != null) return f;
        }
        return null;
    }

    private static AccessibilityNodeInfo clickable(AccessibilityNodeInfo n) {
        while (n != null && !n.isClickable()) n = n.getParent();
        return n;
    }
}
