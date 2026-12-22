package ru.kgu.taskcalendar

import android.app.Application

// Этот класс система создаёт первым, раньше любого экрана.
class CalendarApp : Application() {

    override fun onCreate() {
        super.onCreate()
        UiSettings.applySaved(this)
        ReminderCenter.prepareChannel(this)
    }
}