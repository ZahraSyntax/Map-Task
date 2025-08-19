package com.bazzi.map.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface UserDao {
    @Insert
    suspend fun insertUser(user: UserEntity)

    @Query("SELECT * FROM users WHERE userName = :userName AND password = :password")
    suspend fun getUser(userName: String, password: String) : UserEntity?
}