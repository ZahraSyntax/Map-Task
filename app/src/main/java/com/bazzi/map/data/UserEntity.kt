package com.bazzi.map.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity (
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
                    val name: String,
                    val lastName: String,
                    val age: Int,
                    val dateOfBirth: String,
                    val userName: String,
                    val password: String
)