package com.example.farmer.session

import android.content.Context
import android.content.SharedPreferences

/**
 * Session Manager to handle user login sessions using SharedPreferences
 */
class SessionManager(context: Context) {
    
    private val prefs: SharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    private val editor: SharedPreferences.Editor = prefs.edit()
    
    companion object {
        private const val PREF_NAME = "FarmerAppSession"
        private const val KEY_IS_LOGGED_IN = "isLoggedIn"
        private const val KEY_USER_ID = "userId"
        private const val KEY_USER_NAME = "userName"
        private const val KEY_USER_TYPE = "userType"
        
        // Dummy credentials for farmer login
        const val DUMMY_FARMER_ID = "dinesh"
        const val DUMMY_FARMER_PASSWORD = "farmer@123"
        const val DUMMY_FARMER_NAME = "Bhaveesh"
    }
    
    /**
     * Create login session
     */
    fun createLoginSession(userId: String, userName: String, userType: String = "farmer") {
        editor.putBoolean(KEY_IS_LOGGED_IN, true)
        editor.putString(KEY_USER_ID, userId)
        editor.putString(KEY_USER_NAME, userName)
        editor.putString(KEY_USER_TYPE, userType)
        editor.apply()
    }
    
    /**
     * Check if user is logged in
     */
    fun isLoggedIn(): Boolean {
        return prefs.getBoolean(KEY_IS_LOGGED_IN, false)
    }

    fun getFarmerName(): String? {
        return prefs.getString(DUMMY_FARMER_NAME,null)
    }
    
    /**
     * Get logged in user ID
     */
    fun getUserId(): String? {
        return prefs.getString(KEY_USER_ID, null)
    }
    
    /**
     * Get logged in user name
     */
    fun getUserName(): String? {
        return prefs.getString(KEY_USER_NAME, null)
    }
    
    /**
     * Get user type
     */
    fun getUserType(): String? {
        return prefs.getString(KEY_USER_TYPE, null)
    }
    
    /**
     * Logout user - clear all session data
     */
    fun logout() {
        editor.clear()
        editor.apply()
    }
    
    /**
     * Validate dummy credentials
     */
    fun validateCredentials(userId: String, password: String): Boolean {
        return userId == DUMMY_FARMER_ID && password == DUMMY_FARMER_PASSWORD
    }
}


