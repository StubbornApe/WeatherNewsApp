package com.example.weathernewsapp.ui.news

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.launch
import com.example.weathernewsapp.NewsDetailActivity
import com.example.weathernewsapp.R
import com.example.weathernewsapp.adapter.NewsAdapter
import com.example.weathernewsapp.common.LifecycleLoggingFragment
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class NewsFragment : LifecycleLoggingFragment(R.layout.fragment_news) {

    private val viewModel: NewsViewModel by viewModels()

    private var recyclerView: RecyclerView? = null
    private var progressBar: ProgressBar? = null
    private var errorContainer: View? = null
    private var tvError: TextView? = null
    private var btnRetry: Button? = null
    private var adapter: NewsAdapter? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById(R.id.recyclerView)
        progressBar = view.findViewById(R.id.progressBar)
        errorContainer = view.findViewById(R.id.errorContainer)
        tvError = view.findViewById(R.id.tvError)
        btnRetry = view.findViewById(R.id.btnRetry)

        recyclerView?.layoutManager = LinearLayoutManager(requireContext())
        adapter = NewsAdapter(emptyList()) { news ->
            startActivity(NewsDetailActivity.newIntent(requireContext(), news))
        }
        recyclerView?.adapter = adapter

        btnRetry?.setOnClickListener { viewModel.retry() }

        observeUiState()
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state -> render(state) }
            }
        }
    }

    private fun render(state: NewsUiState) {
        when (state) {
            NewsUiState.Idle,
            NewsUiState.Loading -> {
                recyclerView?.visibility = View.GONE
                errorContainer?.visibility = View.GONE
                progressBar?.visibility = View.VISIBLE
            }
            is NewsUiState.Success -> {
                progressBar?.visibility = View.GONE
                errorContainer?.visibility = View.GONE
                recyclerView?.visibility = View.VISIBLE
                adapter?.updateData(state.newsList)
            }
            is NewsUiState.Error -> {
                progressBar?.visibility = View.GONE
                recyclerView?.visibility = View.GONE
                errorContainer?.visibility = View.VISIBLE
                tvError?.text = state.type.userMessage
            }
        }
    }

    override fun onDestroyView() {
        recyclerView = null
        progressBar = null
        errorContainer = null
        tvError = null
        btnRetry = null
        adapter = null
        super.onDestroyView()
    }
}
