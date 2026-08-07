package com.example.weathernewsapp.ui.news

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.weathernewsapp.common.NetworkResult
import com.example.weathernewsapp.data.repository.NewsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class NewsViewModel(app: Application) : AndroidViewModel(app) {

    companion object {
        private const val TAG = "NewsVM"
    }

    private val repository: NewsRepository by lazy { NewsRepository() }

    private val _uiState = MutableStateFlow<NewsUiState>(NewsUiState.Idle)
    val uiState: StateFlow<NewsUiState> = _uiState.asStateFlow()

    init {
        Log.d(TAG, "ViewModel created @ ${System.identityHashCode(this)}")
        loadNews()
    }

    fun retry() {
        Log.d(TAG, "retry requested")
        loadNews()
    }

    private fun loadNews() {
        viewModelScope.launch {
            _uiState.value = NewsUiState.Loading
            when (val result = repository.getNews()) {
                is NetworkResult.Success -> {
                    Log.d(TAG, "loadNews: -> Success(${result.data.size} items)")
                    _uiState.value = NewsUiState.Success(result.data)
                }
                is NetworkResult.Error -> {
                    Log.d(TAG, "loadNews: -> Error(${result.type.userMessage})")
                    _uiState.value = NewsUiState.Error(result.type)
                }
                NetworkResult.Loading -> {
                    _uiState.value = NewsUiState.Loading
                }
            }
        }
    }
}
