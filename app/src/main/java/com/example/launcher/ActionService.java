package com.example.launcher;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.view.accessibility.AccessibilityEvent;

// Служба специальных возможностей: открывает шторку уведомлений и блокирует экран.
// Работает, только если пользователь включил её в настройках специальных возможностей.
public class ActionService extends AccessibilityService {
    private static ActionService instance;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // События не нужны: сервис только выполняет глобальные действия.
    }

    @Override
    public void onInterrupt() {
    }

    @Override
    public boolean onUnbind(Intent intent) {
        instance = null;
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        instance = null;
        super.onDestroy();
    }

    public static boolean shade() {
        return instance != null && instance.performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS);
    }

    public static boolean lock() {
        // Блокировка через службу доступна с Android 9 (API 28).
        return instance != null && instance.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN);
    }
}
