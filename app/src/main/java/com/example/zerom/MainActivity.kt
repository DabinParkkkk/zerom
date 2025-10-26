package com.example.zerom

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.kakao.sdk.auth.model.OAuthToken
import com.kakao.sdk.common.KakaoSdk
import com.kakao.sdk.common.util.Utility
import com.kakao.sdk.user.UserApiClient

class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val keyHash = Utility.getKeyHash(this)
        Log.d("KakaoKeyHash", "Hash: $keyHash")

        Log.d("DEBUG_FLOW", "MainActivity 시작됨")

        // Firebase 초기화
        FirebaseApp.initializeApp(this)
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        Log.d("DEBUG_FLOW", "Firebase 초기화 완료")

        // 카카오 SDK 초기화
        KakaoSdk.init(this, getString(R.string.kakao_app_key))
        Log.d("DEBUG_FLOW", "Kakao SDK 초기화 완료")

        val kakaoLoginButton: Button = findViewById(R.id.kakaoLoginButton)
        kakaoLoginButton.setOnClickListener {
            Log.d("DEBUG_FLOW", "카카오 로그인 버튼 클릭됨")
            kakaoLogin()
        }
    }

    private fun kakaoLogin() {
        Log.d("DEBUG_FLOW", "kakaoLogin() 진입")

        val callback: (OAuthToken?, Throwable?) -> Unit = { token, error ->
            if (error != null) {
                Log.e("KAKAO_LOGIN", "로그인 실패", error)
            } else if (token != null) {
                Log.i("KAKAO_LOGIN", "로그인 성공 ${token.accessToken}")

                Log.d("DEBUG_FLOW", "사용자 정보 요청 시도")
                UserApiClient.instance.me { user, meError ->
                    if (meError != null) {
                        Log.e("KAKAO_USER", "사용자 정보 요청 실패", meError)
                        return@me
                    } else if (user != null) {
                        Log.d("DEBUG_FLOW", "사용자 정보 요청 성공: ${user.id}")

                        val userId = user.id.toString()
                        val nickname = user.kakaoAccount?.profile?.nickname ?: "Unknown"
                        val profileImage = user.kakaoAccount?.profile?.thumbnailImageUrl

                        val userMap = hashMapOf(
                            "id" to userId,
                            "nickname" to nickname,
                            "profileImage" to profileImage,
                            "token" to token.accessToken
                        )

                        Log.d("DEBUG_FLOW", "Firestore 저장 시도: $userMap")

                        db.collection("users").document(userId).set(userMap)
                            .addOnSuccessListener {
                                Log.d("FIREBASE", "사용자 정보 저장 성공")
                                val intent = Intent(this, HomeActivity::class.java)
                                startActivity(intent)
                                finish()
                            }
                            .addOnFailureListener { e ->
                                Log.e("FIREBASE", "사용자 정보 저장 실패", e)
                            }
                    }
                }
            }
        }

        if (UserApiClient.instance.isKakaoTalkLoginAvailable(this)) {
            Log.d("DEBUG_FLOW", "카카오톡 앱 로그인 시도")
            UserApiClient.instance.loginWithKakaoTalk(this, callback = callback)
        } else {
            Log.d("DEBUG_FLOW", "카카오 계정 로그인 시도")
            UserApiClient.instance.loginWithKakaoAccount(this, callback = callback)
        }
    }
}
