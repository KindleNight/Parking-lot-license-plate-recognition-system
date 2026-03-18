package com.example.recognizeforlicenseplate;

import android.annotation.SuppressLint;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import androidx.annotation.Nullable;

public class DBOpenHelper extends SQLiteOpenHelper {
    private static final int DATABASE_VERSION = 1;// 数据库版本

    private static final String DATABASE_NAME = "recognition_license_plate";

    public static final String COLUMN_ID = "id";
    public static final String COLUMN_LP = "licensePlate";
    public static final String COLUMN_TIME = "time";

    public DBOpenHelper(@Nullable Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // 创建数据库sql语句并执行
        String sql = "CREATE TABLE License_plate (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "licensePlate TEXT," +
                "time TEXT" +
                ")";
        db.execSQL(sql);
    }

    public boolean search_licensePlate(String str) {
        SQLiteDatabase db = this.getWritableDatabase();

        Cursor cursor = db.rawQuery(
                "select * from   License_plate  where   licensePlate=? ",
                new String[] {str});
        while (cursor.moveToNext()) {
            db.close();
            Log.i("DBOpenHelper", str + "在数据库已存在,return true");
            return true;// //数据库已存在，返回true
        }
        db.close();
        Log.i("DBOpenHelper", str + "在数据库不存在，return false");
        return false;// //在数据库以前存在 false
    }

    @SuppressLint("Range")
    public String getTimeForLicensePlate(String str) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;
        String timeValue = null;

        try {
            cursor = db.query("License_plate", new String[]{COLUMN_TIME}, COLUMN_LP + "=?",
                    new String[]{str}, null, null, null);

            if (cursor.moveToFirst()) {
                timeValue = cursor.getString(cursor.getColumnIndex(COLUMN_TIME));
            }
        } catch (Exception e) {
            Log.e("DBOpenHelper", "Error querying database for time with licensePlate", e);
        } finally {
            if (cursor != null) {
                cursor.close();
            }
            db.close();
        }

        return timeValue;
    }

    public void deleteEntryForLicensePlate(String licensePlate) {
        SQLiteDatabase db = this.getWritableDatabase();
        try {
            db.delete("License_plate", COLUMN_LP + "=?", new String[]{licensePlate});
        } catch (Exception e) {
            Log.e("DBOpenHelper", "Error deleting entry for licensePlate", e);
        } finally {
            db.close();
        }
    }


    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // 检查旧版本并执行逐步升级
        switch (oldVersion) {
            case 1:
                db.execSQL("ALTER TABLE " + COLUMN_LP + " ADD COLUMN " + "new_column_name" + " VARCHAR(50)");
                break;

            case 2:
                 db.execSQL("ALTER TABLE " + COLUMN_LP + " ADD COLUMN " + "another_new_column" + " INTEGER");
                break;

            default:
                Log.i("DBOpenHelper", "版本超出认知！");
                break;
        }
    }
}
