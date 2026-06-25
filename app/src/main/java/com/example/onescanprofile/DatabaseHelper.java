package com.example.onescanprofile;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "profile.db";
    private static final int DB_VERSION = 3; // Incremented version for database upgrade
    private static final String TABLE_NAME = "user";
    private static final String COL_ID = "id";
    private static final String COL_NAME = "name";
    private static final String COL_GITHUB = "github";
    private static final String COL_LINKEDIN = "linkedin";
    private static final String COL_RESUME = "resume";
    private static final String COL_EMAIL = "email";
    private static final String COL_PHONE = "phone";
    private static final String COL_PHOTO_PATH = "photo_path";

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Create new table structure without email and phone fields
        db.execSQL("CREATE TABLE " + TABLE_NAME + "(" +
                COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_NAME + " TEXT, " +
                COL_EMAIL + " TEXT, " +
                COL_PHONE + " TEXT, " +
                COL_GITHUB + " TEXT, " +
                COL_LINKEDIN + " TEXT, " +
                COL_RESUME + " TEXT, " +
                COL_PHOTO_PATH + " TEXT)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 3) {
            // Create a new table with the updated schema
            db.execSQL("CREATE TABLE user_new (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "name TEXT, " +
                    "email TEXT, " +
                    "phone TEXT, " +
                    "github TEXT, " +
                    "linkedin TEXT, " +
                    "resume TEXT, " +
                    "photo_path TEXT)");
                    
            // Copy data from old table to new table
            db.execSQL("INSERT INTO user_new (id, name, github, linkedin, resume) " +
                     "SELECT id, name, github, linkedin, resume FROM " + TABLE_NAME);
                     
            // Drop old table and rename new one
            db.execSQL("DROP TABLE " + TABLE_NAME);
            db.execSQL("ALTER TABLE user_new RENAME TO " + TABLE_NAME);
        }
    }

    public void saveUser(String name, String email, String phone, String github, String linkedin, String resume, String photoPath) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_NAME, null, null);
        ContentValues values = new ContentValues();
        values.put(COL_NAME, name);
        values.put(COL_EMAIL, email);
        values.put(COL_PHONE, phone);
        values.put(COL_GITHUB, github);
        values.put(COL_LINKEDIN, linkedin);
        values.put(COL_RESUME, resume);
        values.put(COL_PHOTO_PATH, photoPath);
        db.insert(TABLE_NAME, null, values);
        db.close();
    }

    public Cursor getUser() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM " + TABLE_NAME + " LIMIT 1", null);
    }
}
