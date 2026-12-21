package ru.kgu.taskcalendar

import android.app.Application


class CalendarApp : Application() {

    override fun onCreate() {
        super.onCreate()
        ReminderCenter.prepareChannel(this)
    }
}