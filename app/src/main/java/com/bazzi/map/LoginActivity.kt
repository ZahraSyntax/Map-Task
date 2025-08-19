package com.bazzi.map

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.bazzi.map.data.AppDatabase
import com.bazzi.map.databinding.ActivityLoginBinding
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val db = AppDatabase.getDatabase(this)
        val userDao = db.userDao()

        binding.submitBtn.setOnClickListener {
            val userName = binding.userNameEt.text.toString().trim()
            val password = binding.passwordEt.text.toString().trim()

            if(userName.isNotEmpty() && password.isNotEmpty()){
                lifecycleScope.launch {
                    val user = userDao.getUser(userName, password)
                    if (user != null) {
                        Toast.makeText(this@LoginActivity, "با موفقیت وارد شدید", Toast.LENGTH_SHORT).show()

                        val sharedPref = getSharedPreferences("user_session", MODE_PRIVATE)
                        sharedPref.edit().putBoolean("isLoggedIn", true).apply()

                        val intent = Intent(this@LoginActivity, MapActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                    } else {
                        Toast.makeText(this@LoginActivity, "نام کاربری یا رمز عبور اشتباه است", Toast.LENGTH_SHORT).show()
                    }
                }
            } else {
                Toast.makeText(this@LoginActivity, "تمامی فیلد هارا پر کنید", Toast.LENGTH_SHORT).show()
            }
        }
    }
}