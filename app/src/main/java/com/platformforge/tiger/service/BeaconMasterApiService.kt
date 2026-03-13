package com.platformforge.tiger.service

import com.platformforge.tiger.network.ApiConstants
import retrofit2.Response
import retrofit2.http.GET

/**
 * 비콘 마스터 관리 API 서비스
 *
 * 서버에 등록된 비콘 MAC 주소 목록을 가져오는 API
 */
interface BeaconMasterApiService {
    /**
     * 등록된 비콘 MAC 주소 목록 조회
     *
     * @return List<String> 비콘 MAC 주소 배열 (예: ["BCN-REL-001", "BCN-DFAC-23"])
     */
    @GET(ApiConstants.MainEndpoints.BEACON_MASTERS)
    suspend fun getBeaconMasters(): Response<List<String>>
}
