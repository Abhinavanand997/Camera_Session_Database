package com.example.camerasession

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.camerasession.databinding.ActivityMainBinding
import com.example.camerasession.ui.SessionAdapter
import com.example.camerasession.viewmodel.SessionViewModel

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var sessionViewModel: SessionViewModel
    private lateinit var sessionAdapter: SessionAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        sessionViewModel = ViewModelProvider(this)[SessionViewModel::class.java]

        setupRecyclerView()
        setupClickListeners()
        observeSessions()
    }

    private fun setupRecyclerView() {
        sessionAdapter = SessionAdapter { session ->
            // Navigate to SessionDetailActivity when session is clicked
            val intent = Intent(this, SessionDetailActivity::class.java)
            intent.putExtra("sessionId", session.sessionId)
            startActivity(intent)
        }

        binding.recyclerViewSessions.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = sessionAdapter
        }
    }

    private fun setupClickListeners() {
        // FAB - Create New Session
        binding.fabNewSession.setOnClickListener {
            openSessionForm()
        }


        // Search functionality
        binding.btnSearch.setOnClickListener {
            val sessionId = binding.etSearchSessionId.text.toString().trim()
            if (sessionId.isNotEmpty()) {
                searchSession(sessionId)
            } else {
                Toast.makeText(this, "Please enter a Session ID", Toast.LENGTH_SHORT).show()
            }
        }

        // Search on Enter key press
        binding.etSearchSessionId.setOnEditorActionListener { _, _, _ ->
            val sessionId = binding.etSearchSessionId.text.toString().trim()
            if (sessionId.isNotEmpty()) {
                searchSession(sessionId)
            }
            true
        }
    }

    private fun openSessionForm() {
        val intent = Intent(this, SessionFormActivity::class.java)
        startActivity(intent)
    }

    private fun observeSessions() {
        // Observe all sessions and update RecyclerView
        sessionViewModel.allSessions.observe(this) { sessions ->
            sessionAdapter.updateSessions(sessions)
            updateEmptyState(sessions.isEmpty())
        }
    }

    private fun updateEmptyState(isEmpty: Boolean) {
        if (isEmpty) {
            // Show empty state, hide RecyclerView
            binding.layoutEmptyState.visibility = View.VISIBLE
            binding.recyclerViewSessions.visibility = View.GONE
        } else {
            // Show RecyclerView, hide empty state
            binding.layoutEmptyState.visibility = View.GONE
            binding.recyclerViewSessions.visibility = View.VISIBLE
        }
    }

    private fun searchSession(sessionId: String) {
        sessionViewModel.getSessionById(sessionId).observe(this) { session ->
            if (session != null) {
                // Session found - navigate to details
                val intent = Intent(this, SessionDetailActivity::class.java)
                intent.putExtra("sessionId", session.sessionId)
                startActivity(intent)

                // Clear search text
                binding.etSearchSessionId.setText("")
            } else {
                Toast.makeText(this, "Session not found: $sessionId", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Sync database with file system when returning to MainActivity
        sessionViewModel.syncSessionsWithFileSystem(this)
    }
}
