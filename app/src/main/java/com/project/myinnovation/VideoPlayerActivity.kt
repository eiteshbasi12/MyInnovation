package com.project.myinnovation

import android.net.Uri
import android.os.Bundle
import android.widget.MediaController
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.project.myinnovation.databinding.ActivityVideoPlayerBinding

class VideoPlayerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityVideoPlayerBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityVideoPlayerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val videoTitle = intent.getStringExtra("VIDEO_TITLE") ?: "Demo Video"
        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = videoTitle
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        val videoResId = intent.getIntExtra("VIDEO_RES_ID", -1)
        if (videoResId != -1) {
            val videoPath = "android.resource://$packageName/$videoResId"
            val uri = Uri.parse(videoPath)
            
            val mediaController = MediaController(this)
            mediaController.setAnchorView(binding.videoView)
            
            binding.videoView.setMediaController(mediaController)
            binding.videoView.setVideoURI(uri)
            binding.videoView.requestFocus()
            
            binding.videoView.setOnPreparedListener {
                it.start()
            }
            
            binding.videoView.setOnErrorListener { _, _, _ ->
                Toast.makeText(this, "Error playing video", Toast.LENGTH_SHORT).show()
                true
            }
        } else {
            Toast.makeText(this, "Video not found", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}
