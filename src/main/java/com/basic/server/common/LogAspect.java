package com.basic.server.common;

import com.basic.server.model.vo.UserVO;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Slf4j
public class LogAspect {

    @Around("@annotation(logAnnotation)")
    public Object around(ProceedingJoinPoint point, Log logAnnotation) throws Throwable {
        long beginTime = System.currentTimeMillis();
        
        // Execute the method
        Object result = point.proceed();
        
        // Log user info and execution time
        long time = System.currentTimeMillis() - beginTime;
        saveLog(point, logAnnotation, time);
        
        return result;
    }

    private void saveLog(ProceedingJoinPoint joinPoint, Log logAnnotation, long time) {
        UserVO user = UserContext.getUser();
        String username = (user != null) ? user.getUsername() : "anonymous";
        String realName = (user != null) ? user.getRealName() : "anonymous";
        String organization = (user != null) ? user.getOrganization() : "N/A";
        
        log.info("Operation: {}, User: {} ({}), Org: {}, Time: {}ms", 
                logAnnotation.value(), username, realName, organization, time);
        
        if (user != null && user.getRoles() != null) {
            log.debug("User Roles: {}", user.getRoles());
        }
    }
}
