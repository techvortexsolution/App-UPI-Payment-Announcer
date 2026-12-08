package com.vortex.upipaymentannouncer.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class PaymentDb(context: Context) : SQLiteOpenHelper(context, "payvani.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE payments(
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              amount_paise INTEGER NOT NULL,
              sender TEXT,
              app_package TEXT NOT NULL,
              app_name TEXT NOT NULL,
              ts INTEGER NOT NULL,
              raw TEXT NOT NULL DEFAULT '',
              note TEXT NOT NULL DEFAULT '',
              favorite INTEGER NOT NULL DEFAULT 0,
              announced INTEGER NOT NULL DEFAULT 1
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_payments_ts ON payments(ts)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun insert(p: Payment): Long = writableDatabase.insert("payments", null, p.toValues())

    fun update(p: Payment) {
        writableDatabase.update("payments", p.toValues(), "id=?", arrayOf(p.id.toString()))
    }

    fun delete(id: Long) {
        writableDatabase.delete("payments", "id=?", arrayOf(id.toString()))
    }

    fun clear() {
        writableDatabase.delete("payments", null, null)
    }

    fun all(): List<Payment> =
        readableDatabase.rawQuery("SELECT * FROM payments ORDER BY ts DESC", null).use { c ->
            buildList { while (c.moveToNext()) add(c.toPayment()) }
        }

    private fun Payment.toValues() = ContentValues().apply {
        put("amount_paise", amountPaise)
        put("sender", sender)
        put("app_package", appPackage)
        put("app_name", appName)
        put("ts", timestamp)
        put("raw", rawText)
        put("note", note)
        put("favorite", if (favorite) 1 else 0)
        put("announced", if (announced) 1 else 0)
    }

    private fun Cursor.toPayment() = Payment(
        id = getLong(getColumnIndexOrThrow("id")),
        amountPaise = getLong(getColumnIndexOrThrow("amount_paise")),
        sender = getString(getColumnIndexOrThrow("sender")),
        appPackage = getString(getColumnIndexOrThrow("app_package")),
        appName = getString(getColumnIndexOrThrow("app_name")),
        timestamp = getLong(getColumnIndexOrThrow("ts")),
        rawText = getString(getColumnIndexOrThrow("raw")),
        note = getString(getColumnIndexOrThrow("note")),
        favorite = getInt(getColumnIndexOrThrow("favorite")) == 1,
        announced = getInt(getColumnIndexOrThrow("announced")) == 1,
    )
}
