package houduan;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.campus.activity.dto.ActivityCreateDTO;
import com.campus.activity.dto.ActivityQueryDTO;
import com.campus.activity.dto.ActivityUpdateDTO;
import com.campus.activity.entity.Activity;
import com.campus.activity.mapper.ActivityMapper;
import com.campus.activity.service.ActivityService;
import com.campus.activity.service.CacheService;
import com.campus.activity.vo.ActivityDetailVO;
import com.campus.activity.vo.ActivityVO;
import com.campus.common.exception.BusinessException;
import com.campus.common.utils.BeanCopyUtil;
import com.campus.common.utils.RedisUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class ActivityServiceImpl extends ServiceImpl<ActivityMapper, Activity> implements ActivityService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final CacheService cacheService;
    private final RedisUtil redisUtil;

    private static final String ACTIVITY_KEY_PREFIX = "activity:";
    private static final String ACTIVITY_LIST_KEY_PREFIX = "activity:list:";
    private static final String ACTIVITY_LOCK_KEY_PREFIX = "lock:activity:";
    private static final String ACTIVITY_COUNTER_KEY_PREFIX = "counter:activity:";

    @Override
    @Cacheable(value = "activityDetail", key = "#activityId")
    public ActivityDetailVO getActivityDetail(Long activityId) {
        log.info("查询数据库获取活动详情，活动ID: {}", activityId);

        Activity activity = this.getById(activityId);
        if (activity == null) {
            // 防止缓存穿透：缓存空值
            redisTemplate.opsForValue().set(ACTIVITY_KEY_PREFIX + activityId, "", 5, TimeUnit.MINUTES);
            throw new BusinessException("活动不存在");
        }

        return BeanCopyUtil.copy(activity, ActivityDetailVO.class);
    }

    @Override
    public ActivityDetailVO getActivityWithLock(Long activityId) {
        String cacheKey = ACTIVITY_KEY_PREFIX + activityId;
        String lockKey = ACTIVITY_LOCK_KEY_PREFIX + activityId;

        // 1. 先查缓存
        ActivityDetailVO activity = (ActivityDetailVO) redisTemplate.opsForValue().get(cacheKey);
        if (activity != null) {
            return activity;
        }

        // 2. 获取分布式锁
        Boolean lockAcquired = redisTemplate.opsForValue()
                .setIfAbsent(lockKey, "1", 30, TimeUnit.SECONDS);

        if (Boolean.TRUE.equals(lockAcquired)) {
            try {
                // 3. 再次检查缓存（双检锁）
                activity = (ActivityDetailVO) redisTemplate.opsForValue().get(cacheKey);
                if (activity != null) {
                    return activity;
                }

                // 4. 查询数据库
                Activity dbActivity = this.getById(activityId);
                if (dbActivity != null) {
                    activity = BeanCopyUtil.copy(dbActivity, ActivityDetailVO.class);
                    redisTemplate.opsForValue()
                            .set(cacheKey, activity, 30, TimeUnit.MINUTES);
                } else {
                    // 防止缓存穿透：缓存空值
                    redisTemplate.opsForValue()
                            .set(cacheKey, "", 5, TimeUnit.MINUTES);
                    throw new BusinessException("活动不存在");
                }

                return activity;
            } finally {
                // 释放锁
                redisTemplate.delete(lockKey);
            }
        } else {
            // 等待并重试
            try {
                Thread.sleep(100);
                return getActivityWithLock(activityId);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new BusinessException("获取活动信息失败");
            }
        }
    }

    @Override
    public Page<ActivityVO> getActivityList(ActivityQueryDTO queryDTO) {
        String cacheKey = ACTIVITY_LIST_KEY_PREFIX + queryDTO.hashCode();

        // 尝试从缓存获取
        Page<ActivityVO> cachedPage = (Page<ActivityVO>) redisTemplate.opsForValue().get(cacheKey);
        if (cachedPage != null) {
            return cachedPage;
        }

        // 构建查询条件
        LambdaQueryWrapper<Activity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Activity::getStatus, Activity.Status.ACTIVE.getCode());

        if (queryDTO.getSchoolId() != null) {
            wrapper.eq(Activity::getSchoolId, queryDTO.getSchoolId());
        }

        if (StringUtils.hasText(queryDTO.getKeyword())) {
            wrapper.and(w -> w.like(Activity::getTitle, queryDTO.getKeyword())
                    .or().like(Activity::getDescription, queryDTO.getKeyword()));
        }

        if (queryDTO.getStartTime() != null) {
            wrapper.ge(Activity::getStartTime, queryDTO.getStartTime());
        }

        if (queryDTO.getEndTime() != null) {
            wrapper.le(Activity::getEndTime, queryDTO.getEndTime());
        }

        // 排序
        if (StringUtils.hasText(queryDTO.getSortField())) {
            if ("startTime".equals(queryDTO.getSortField())) {
                wrapper.orderByAsc(Activity::getStartTime);
            } else if ("createdTime".equals(queryDTO.getSortField())) {
                wrapper.orderByDesc(Activity::getCreateTime);
            }
        } else {
            wrapper.orderByDesc(Activity::getCreateTime);
        }

        // 分页查询
        Page<Activity> page = new Page<>(queryDTO.getPage(), queryDTO.getSize());
        Page<Activity> result = this.page(page, wrapper);

        // 转换为VO
        Page<ActivityVO> voPage = new Page<>();
        BeanCopyUtil.copyPage(result, voPage, ActivityVO.class);

        // 缓存结果
        redisTemplate.opsForValue().set(cacheKey, voPage, 5, TimeUnit.MINUTES);

        return voPage;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @Caching(evict = {
            @CacheEvict(value = "activityDetail", key = "#dto.id"),
            @CacheEvict(value = "activityList", allEntries = true)
    })
    public Boolean createActivity(ActivityCreateDTO dto) {
        Activity activity = BeanCopyUtil.copy(dto, Activity.class);
        activity.setStatus(Activity.Status.ACTIVE.getCode());
        activity.setRegisteredCount(0);

        boolean saved = this.save(activity);
        if (saved) {
            // 初始化计数器
            String counterKey = ACTIVITY_COUNTER_KEY_PREFIX + activity.getId();
            redisTemplate.opsForValue().set(counterKey, 0);

            // 清除相关缓存
            clearActivityListCache();
        }

        return saved;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @Caching(evict = {
            @CacheEvict(value = "activityDetail", key = "#dto.id"),
            @CacheEvict(value = "activityList", allEntries = true)
    })
    public Boolean updateActivity(ActivityUpdateDTO dto) {
        Activity activity = BeanCopyUtil.copy(dto, Activity.class);
        boolean updated = this.updateById(activity);

        if (updated) {
            // 清除缓存
            clearActivityListCache();
        }

        return updated;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @Caching(evict = {
            @CacheEvict(value = "activityDetail", key = "#activityId"),
            @CacheEvict(value = "activityList", allEntries = true)
    })
    public Boolean deleteActivity(Long activityId) {
        // 逻辑删除
        Activity activity = new Activity();
        activity.setId(activityId);
        activity.setStatus(Activity.Status.DELETED.getCode());

        boolean deleted = this.updateById(activity);

        if (deleted) {
            // 清除计数器
            String counterKey = ACTIVITY_COUNTER_KEY_PREFIX + activityId;
            redisTemplate.delete(counterKey);

            // 清除相关缓存
            clearActivityListCache();
        }

        return deleted;
    }

    @Override
    public List<ActivityVO> getHotActivities(Integer limit) {
        // 获取热门活动（按报名人数排序）
        LambdaQueryWrapper<Activity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Activity::getStatus, Activity.Status.ACTIVE.getCode())
                .gt(Activity::getStartTime, LocalDateTime.now())
                .orderByDesc(Activity::getRegisteredCount)
                .last("LIMIT " + limit);

        List<Activity> activities = this.list(wrapper);
        return BeanCopyUtil.copyList(activities, ActivityVO.class);
    }

    @Override
    public List<ActivityVO> getRecentActivities(Integer limit) {
        // 获取近期活动（一周内）
        LocalDateTime oneWeekLater = LocalDateTime.now().plusWeeks(1);

        LambdaQueryWrapper<Activity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Activity::getStatus, Activity.Status.ACTIVE.getCode())
                .between(Activity::getStartTime, LocalDateTime.now(), oneWeekLater)
                .orderByAsc(Activity::getStartTime)
                .last("LIMIT " + limit);

        List<Activity> activities = this.list(wrapper);
        return BeanCopyUtil.copyList(activities, ActivityVO.class);
    }

    @Scheduled(cron = "0 0/30 * * * ?")
    public void preheatHotActivities() {
        log.info("开始预热热门活动缓存");

        // 获取未来1小时内开始的热门活动
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime oneHourLater = now.plusHours(1);

        LambdaQueryWrapper<Activity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Activity::getStatus, Activity.Status.ACTIVE.getCode())
                .between(Activity::getStartTime, now, oneHourLater)
                .gt(Activity::getQuota, 0)
                .orderByDesc(Activity::getRegisteredCount)
                .last("LIMIT 20");

        List<Activity> hotActivities = this.list(wrapper);

        for (Activity activity : hotActivities) {
            String key = ACTIVITY_KEY_PREFIX + activity.getId();
            ActivityDetailVO detailVO = BeanCopyUtil.copy(activity, ActivityDetailVO.class);
            redisTemplate.opsForValue().set(key, detailVO, 1, TimeUnit.HOURS);

            log.debug("预热活动缓存: {}", activity.getTitle());
        }

        log.info("热门活动缓存预热完成，共预热{}个活动", hotActivities.size());
    }

    @Scheduled(cron = "0 0 0 * * ?")
    public void updateActivityStatus() {
        log.info("开始更新活动状态");

        // 更新已过期的活动状态
        LambdaQueryWrapper<Activity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Activity::getStatus, Activity.Status.ACTIVE.getCode())
                .lt(Activity::getEndTime, LocalDateTime.now());

        List<Activity> expiredActivities = this.list(wrapper);

        for (Activity activity : expiredActivities) {
            activity.setStatus(Activity.Status.ENDED.getCode());
            this.updateById(activity);

            // 清除缓存
            String cacheKey = ACTIVITY_KEY_PREFIX + activity.getId();
            redisTemplate.delete(cacheKey);
        }

        log.info("活动状态更新完成，共更新{}个活动", expiredActivities.size());
    }

    private void clearActivityListCache() {
        // 清除所有活动列表缓存
        String pattern = ACTIVITY_LIST_KEY_PREFIX + "*";
        redisUtil.deleteByPattern(pattern);
    }
}