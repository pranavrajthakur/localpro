package com.example.ca4localpro.data.remote

import com.example.ca4localpro.data.model.ServiceCategory
import com.example.ca4localpro.data.model.ServiceProvider
import com.example.ca4localpro.data.repository.MockServiceRepository
import com.example.ca4localpro.data.repository.ServiceRepository
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.Serializable

@Serializable
data class CategoryDto(
    val id: String,
    val name: String,
    val description: String,
    val icon: String,
    val is_active: Boolean,
    val provider_count: Int? = 0
)

@Serializable
data class ProviderDto(
    val id: String,
    val business_name: String,
    val description: String,
    val category: String,
    val experience_years: Int,
    val service_radius: Int? = null,
    val phone: String,
    val profile_image: String?,
    val rating: Float,
    val review_count: Int,
    val starting_price: Double,
    val is_verified: Boolean,
    val is_available: Boolean,
    val location_address: String?
)

@Serializable
data class ProviderServiceDto(
    val id: String,
    val provider_id: String,
    val title: String,
    val description: String,
    val price: Double,
    val duration_text: String
)

class RemoteServiceRepository : ServiceRepository {
    private val supabase = SupabaseClientProvider.client
    private val mockRepository = MockServiceRepository()

    override suspend fun getCategories(): Result<List<ServiceCategory>> {
        return try {
            val dtos: List<CategoryDto> = supabase.postgrest["services"].select().decodeList<CategoryDto>()
            if (dtos.isNotEmpty()) {
                val models = dtos.map { 
                    ServiceCategory(
                        id = it.id,
                        title = it.name,
                        description = it.description,
                        iconName = it.icon,
                        providerCount = it.provider_count ?: 0
                    )
                }
                Result.success(models)
            } else {
                mockRepository.getCategories()
            }
        } catch (e: Exception) {
            mockRepository.getCategories()
        }
    }

    override suspend fun getNearbyProviders(): Result<List<ServiceProvider>> {
        return fetchProviders()
    }

    override suspend fun getRecommendedProviders(): Result<List<ServiceProvider>> {
        return fetchProviders()
    }

    override suspend fun getEmergencyProviders(): Result<List<ServiceProvider>> {
        return try {
            val dtos: List<ProviderDto> = supabase.postgrest["providers"].select().decodeList<ProviderDto>()
            if (dtos.isNotEmpty()) {
                Result.success(dtos.filter { it.is_available }.map { mapProviderDto(it) })
            } else {
                mockRepository.getEmergencyProviders()
            }
        } catch(e: Exception) { 
            mockRepository.getEmergencyProviders() 
        }
    }

    override suspend fun getProvidersByCategory(categoryId: String): Result<List<ServiceProvider>> {
        return try {
            val dtos: List<ProviderDto> = supabase.postgrest["providers"].select().decodeList<ProviderDto>()
            if (dtos.isNotEmpty()) {
                Result.success(dtos.filter { it.category == categoryId }.map { mapProviderDto(it) })
            } else {
                mockRepository.getProvidersByCategory(categoryId)
            }
        } catch(e: Exception) { 
            mockRepository.getProvidersByCategory(categoryId) 
        }
    }

    override suspend fun getProviderById(id: String): Result<ServiceProvider?> {
        return try {
            val dtos: List<ProviderDto> = supabase.postgrest["providers"].select().decodeList<ProviderDto>()
            val dto = dtos.find { it.id == id }
            if (dto != null) {
                Result.success(mapProviderDto(dto))
            } else {
                mockRepository.getProviderById(id)
            }
        } catch (e: Exception) {
            mockRepository.getProviderById(id)
        }
    }

    override suspend fun searchProviders(query: String): Result<List<ServiceProvider>> {
        return searchProvidersFiltered(query = query)
    }

    override suspend fun searchProvidersFiltered(
        query: String,
        categoryId: String?,
        minRating: Float?,
        maxPrice: Double?,
        availableOnly: Boolean,
        sortOption: com.example.ca4localpro.data.repository.SortOption
    ): Result<List<ServiceProvider>> {
        return try {
            val dtos: List<ProviderDto> = supabase.postgrest["providers"].select().decodeList<ProviderDto>()
            if (dtos.isNotEmpty()) {
                var filtered = dtos.map { mapProviderDto(it) }

                if (query.isNotBlank()) {
                    val q = query.lowercase().trim()
                    filtered = filtered.filter {
                        it.name.lowercase().contains(q) ||
                        it.categoryName.lowercase().contains(q) ||
                        it.bio.lowercase().contains(q)
                    }
                }

                if (!categoryId.isNullOrBlank()) {
                    filtered = filtered.filter { it.categoryId.equals(categoryId, ignoreCase = true) }
                }

                if (minRating != null) {
                    filtered = filtered.filter { it.rating >= minRating }
                }

                if (maxPrice != null) {
                    filtered = filtered.filter { it.startingPrice <= maxPrice }
                }

                if (availableOnly) {
                    filtered = filtered.filter { it.isEmergencyAvailable }
                }

                filtered = when (sortOption) {
                    com.example.ca4localpro.data.repository.SortOption.RATING_DESC -> filtered.sortedByDescending { it.rating }
                    com.example.ca4localpro.data.repository.SortOption.PRICE_ASC -> filtered.sortedBy { it.startingPrice }
                    com.example.ca4localpro.data.repository.SortOption.PRICE_DESC -> filtered.sortedByDescending { it.startingPrice }
                    com.example.ca4localpro.data.repository.SortOption.DISTANCE_ASC -> filtered.sortedBy { it.distanceKm }
                }

                Result.success(filtered)
            } else {
                mockRepository.searchProvidersFiltered(query, categoryId, minRating, maxPrice, availableOnly, sortOption)
            }
        } catch (e: Exception) {
            mockRepository.searchProvidersFiltered(query, categoryId, minRating, maxPrice, availableOnly, sortOption)
        }
    }

    private suspend fun fetchProviders(): Result<List<ServiceProvider>> {
        return try {
            val dtos: List<ProviderDto> = supabase.postgrest["providers"].select().decodeList<ProviderDto>()
            if (dtos.isNotEmpty()) {
                Result.success(dtos.map { mapProviderDto(it) })
            } else {
                mockRepository.getNearbyProviders()
            }
        } catch (e: Exception) {
            mockRepository.getNearbyProviders()
        }
    }

    private fun mapProviderDto(dto: ProviderDto): ServiceProvider {
        return ServiceProvider(
            id = dto.id,
            name = dto.business_name,
            avatarUrl = dto.profile_image,
            categoryId = dto.category,
            categoryName = dto.category,
            rating = dto.rating,
            reviewCount = dto.review_count,
            distanceKm = dto.service_radius?.toDouble() ?: 2.0,
            startingPrice = dto.starting_price,
            isVerified = dto.is_verified,
            isEmergencyAvailable = dto.is_available,
            yearsExperience = dto.experience_years,
            bio = dto.description,
            locationAddress = dto.location_address ?: "",
            phone = dto.phone,
            servicesOffered = emptyList(),
            reviews = emptyList()
        )
    }
}
