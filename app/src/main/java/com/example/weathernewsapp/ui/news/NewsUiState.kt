package com.example.weathernewsapp.ui.news

import com.example.weathernewsapp.common.ErrorType
import com.example.weathernewsapp.model.News

sealed interface NewsUiState {
    data object Idle : NewsUiState
    data object Loading : NewsUiState
    data class Success(val newsList: List<News>) : NewsUiState
    data class Error(val type: ErrorType) : NewsUiState
}
