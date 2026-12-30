package com.critetiontech.ctvitalio.data.remote.network

 import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HeaderMap
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.QueryMap
import retrofit2.http.Url

import retrofit2.http.Query




interface ApiService {
    @GET
    suspend fun dynamicGet(
        @Url url: String,
        @HeaderMap headers: Map<String, String> = emptyMap(),
        @QueryMap(encoded = true) params: Map<String, @JvmSuppressWildcards Any>
    ): Response<ResponseBody>

    @POST
    suspend fun dynamicRawPost(
        @Url url: String,
        @HeaderMap headers: Map<String, String> = emptyMap(),
        @Body body: Map<String, @JvmSuppressWildcards Any>
    ): Response<ResponseBody>

    @POST
    suspend fun queryDynamicRawPost(
        @Url url: String,
        @HeaderMap headers: Map<String, String> = emptyMap(),
        @QueryMap(encoded = true) params: Map<String, @JvmSuppressWildcards Any>
    ): Response<ResponseBody>

    /** Same values as query params and as a JSON body, for an API whose servers bind it differently. */
    @POST
    suspend fun queryAndBodyPost(
        @Url url: String,
        @QueryMap(encoded = false) params: Map<String, @JvmSuppressWildcards Any>,
        @Body body: Map<String, @JvmSuppressWildcards Any>
    ): Response<ResponseBody>
    // Add similar annotations for PUT, DELETE, etc.

    @POST
    suspend fun queryDynamicPost(
        @Url url: String,
        @HeaderMap headers: Map<String, String> = emptyMap(),
        @QueryMap(encoded = false) params: Map<String, @JvmSuppressWildcards Any>
    ): Response<ResponseBody>
    // Add similar annotations for PUT, DELETE, etc.


    @POST
    suspend fun queryRawPostApi(
        @Url url: String,
        @HeaderMap headers: Map<String, String> = emptyMap(),
        @QueryMap(encoded = false) params: Map<String, @JvmSuppressWildcards Any>,
        @Body body: Map<String, @JvmSuppressWildcards Any>
    ): Response<ResponseBody>
    @Multipart
    @POST
    suspend fun dynamicMultipartPost(
        @Url url: String,
        @HeaderMap headers: Map<String, String> = emptyMap(),
        @Part parts: List<MultipartBody.Part>
    ): Response<ResponseBody>


    @PUT
    suspend fun dynamicRawPut(
        @Url url: String,
        @HeaderMap headers: Map<String, String> = emptyMap(),
        @Body body: Map<String, @JvmSuppressWildcards Any>
    ): Response<ResponseBody>

    @PUT
    suspend fun dynamicPut(
        @Url url: String,
        @HeaderMap headers: Map<String, String> = emptyMap(),
        @QueryMap(encoded = true) params: Map<String, @JvmSuppressWildcards Any>
    ): Response<ResponseBody>

    @Multipart
    @PUT
    suspend fun dynamicMultipartPut(
        @Url url: String,
        @HeaderMap headers: Map<String, String> = emptyMap(),
        @Part parts: List<MultipartBody.Part>
    ): Response<ResponseBody>
    @Multipart
    @POST
    suspend fun uploadMedia(

        @Url url: String,

        @Query("uhId")
        uhid: String,

        @Query("category")
        category: String,

        @Query("dateTime")
        dateTime: String,

        @Query("clientId")
        clientId: String,

        @Query("subCategory")
        subCategory: String,

        @Query("remark")
        remark: String,

        @Part formFile : MultipartBody.Part

    ): Response<ResponseBody>


    @DELETE
    suspend fun dynamicDelete(
        @Url url: String,
        @HeaderMap headers: Map<String, String> = emptyMap(),
        @QueryMap(encoded = true) params: Map<String, @JvmSuppressWildcards Any> = emptyMap()
    ): Response<ResponseBody>

}