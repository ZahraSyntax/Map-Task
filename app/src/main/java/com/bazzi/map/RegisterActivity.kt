package com.bazzi.map

import android.content.Intent
import android.content.SharedPreferences
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.bazzi.map.data.AppDatabase
import com.bazzi.map.data.UserEntity
import com.bazzi.map.databinding.ActivityRegisterBinding
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRegisterBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val db = AppDatabase.getDatabase(this)
        val userDao = db.userDao()
        binding.submitBtn.setOnClickListener {

            val name = binding.nameEt.text.toString().trim()
            val lastName = binding.lastNameEt.text.toString().trim()
            val age = binding.ageEt.text.toString().trim().toInt()
            val dateOfBirth = binding.yearEt.text.toString().trim() + "/" +
                    binding.monthEt.text.toString().trim() + "/" +
                    binding.dayEt.text.toString().trim()
            val userName = binding.userNameEt.text.toString().trim()
            val password = binding.passwordEt.text.toString().trim()
            val verifyPass = binding.verifyPasswordEt.text.toString().trim()

            if (password != verifyPass) {
                Toast.makeText(this, "رمز عبور درست نیست", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (name.isEmpty() || lastName.isEmpty() || age == null || userName.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "تمام فیلد هارو پر کن", Toast.LENGTH_SHORT).show()
            }

            val user = UserEntity(
                name = name,
                lastName = lastName,
                age = age,
                dateOfBirth = dateOfBirth,
                userName = userName,
                password = password
            )
            lifecycleScope.launch {
                userDao.insertUser(user)
                Toast.makeText(this@RegisterActivity, "ثبت نام موفق", Toast.LENGTH_SHORT).show()

                val sharedPref = getSharedPreferences("user_session", MODE_PRIVATE)
                sharedPref.edit().putBoolean("isLoggedIn", true).apply()

                val intent = Intent(this@RegisterActivity , MapActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
            }
        }
    }

}