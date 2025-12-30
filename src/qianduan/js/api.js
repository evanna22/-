// 在 api.js 的 activityApi 对象中添加以下方法

// 获取学院列表
const schoolApi = {
    // 获取所有学院
    getAllSchools: () => {
        return apiClient.get('/schools');
    },

    // 获取学院详情
    getSchoolDetail: (schoolId) => {
        return apiClient.get(`/schools/${schoolId}`);
    },

    // 创建学院
    createSchool: (schoolData) => {
        return apiClient.post('/schools', schoolData);
    },

    // 更新学院
    updateSchool: (schoolId, schoolData) => {
        return apiClient.put(`/schools/${schoolId}`, schoolData);
    },

    // 删除学院
    deleteSchool: (schoolId) => {
        return apiClient.delete(`/schools/${schoolId}`);
    }
};

// 在 api.js 的 activityApi 对象中添加以下方法
// 获取活动分类
const categoryApi = {
    // 获取所有分类
    getAllCategories: () => {
        return apiClient.get('/categories');
    },

    // 获取分类详情
    getCategoryDetail: (categoryId) => {
        return apiClient.get(`/categories/${categoryId}`);
    },

    // 创建分类
    createCategory: (categoryData) => {
        return apiClient.post('/categories', categoryData);
    },

    // 更新分类
    updateCategory: (categoryId, categoryData) => {
        return apiClient.put(`/categories/${categoryId}`, categoryData);
    },

    // 删除分类
    deleteCategory: (categoryId) => {
        return apiClient.delete(`/categories/${categoryId}`);
    }
};

// 在全局API对象中添加新的API模块
window.api = {
    activity: activityApi,
    registration: registrationApi,
    user: userApi,
    stats: statsApi,
    admin: adminApi,
    school: schoolApi,
    category: categoryApi,
    utils: apiUtils,
    client: apiClient
};