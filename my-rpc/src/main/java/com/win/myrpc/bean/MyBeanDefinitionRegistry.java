package com.win.myrpc.bean;

import com.win.myrpc.annotation.EnableHttpClient;
import com.win.myrpc.annotation.MyHttpClient;
import org.springframework.beans.factory.annotation.AnnotatedBeanDefinition;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.beans.factory.support.BeanDefinitionBuilder;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.context.EnvironmentAware;
import org.springframework.context.ResourceLoaderAware;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.context.annotation.ImportBeanDefinitionRegistrar;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ResourceLoader;
import org.springframework.core.type.AnnotationMetadata;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.util.Assert;
import org.springframework.util.ClassUtils;

import java.beans.Introspector;
import java.util.Map;
import java.util.Set;

/**
 * 1. ImportBeanDefinitionRegistrar类只能通过其他类@Import的方式来加载，通常是启动类或配置类。
 * 2. 使用@Import，如果括号中的类是ImportBeanDefinitionRegistrar的实现类，则会调用接口方法，将其中要注册的类注册成bean
 * 3. 实现该接口的类拥有注册bean的能力
 */
public class MyBeanDefinitionRegistry implements ImportBeanDefinitionRegistrar,//这个是spring管理注册的家伙
        ResourceLoaderAware, EnvironmentAware {

    private Environment environment;

    private ResourceLoader resourceLoader;
//spring需要一个无参构造函数
    public MyBeanDefinitionRegistry(){}

//    调用下面两个方法，获得spring环境和spring目录
    @Override
    public void setEnvironment(Environment environment) {
        this.environment = environment;
    }

    @Override
    public void setResourceLoader(ResourceLoader resourceLoader) {
        this.resourceLoader = resourceLoader;
    }

    @Override
    public void registerBeanDefinitions(AnnotationMetadata metadata, BeanDefinitionRegistry registry) {
//        核心方法，spring进来准备注册这个client
        registerMyHttpClient(metadata,registry);
    }

    private void registerMyHttpClient(AnnotationMetadata metadata, BeanDefinitionRegistry registry) {
//        下面三行代码是找到EnableHttpClient所对应的启动类上这个注解中表明的client所在目录，这个metadata是启动类上的EnableHttpClient注解的元数据
        Map<String, Object> annotationAttributes = metadata.getAnnotationAttributes(EnableHttpClient.class.getCanonicalName());
        //找到Enable注解，获取其中的basePackage属性，此属性标明了@MsHttpClient所在的包
        Object basePackage = annotationAttributes.get("basePackage");
        if (basePackage != null){
//            如果目录不为空，则通过scanner找到所有上面有MyHttpClient的类
            String base = basePackage.toString();
            //ClassPathScanningCandidateComponentProvider是Spring提供的工具，可以按自定义的类型，查找classpath下符合要求的class文件
            ClassPathScanningCandidateComponentProvider scanner = getScanner();
            scanner.setResourceLoader(resourceLoader);//添加目录
            AnnotationTypeFilter annotationTypeFilter = new AnnotationTypeFilter(MyHttpClient.class);//添加过滤条件
            scanner.addIncludeFilter(annotationTypeFilter);
            //上方定义了要找@MsHttpClient注解标识的类，这里进行对应包的扫描,扫描后就找到了所有被@MsHttpClient注解标识的类
            Set<BeanDefinition> candidateComponents = scanner.findCandidateComponents(base);
            for (BeanDefinition candidateComponent : candidateComponents) {
                if (candidateComponent instanceof AnnotatedBeanDefinition){ //如果是被注解的类
                    //这就是被@MyHttpClient注解标识的类
                    AnnotatedBeanDefinition annotatedBeanDefinition = (AnnotatedBeanDefinition) candidateComponent;
                    AnnotationMetadata beanDefinitionMetadata = annotatedBeanDefinition.getMetadata();
//                  获取这个被注解的接口的元数据，并且保证其一定是接口
                    Assert.isTrue(beanDefinitionMetadata.isInterface(),"@MsHttpClient 必须定义在接口上");
                    //获取此注解的属性，
                    Map<String, Object> clientAnnotationAttributes = beanDefinitionMetadata.getAnnotationAttributes(MyHttpClient.class.getCanonicalName());
                    //这里判断是否value设置了值，value为此Bean的名称，定义bean的时候要用
                    String beanName = getClientName(clientAnnotationAttributes, beanDefinitionMetadata);
                    //Bean的定义，通过建造者Builder模式来实现,需要一个参数，FactoryBean的实现类
                    //FactoryBean是一个工厂Bean，可以生成某一个类型Bean实例，它最大的一个作用是：可以让我们自定义Bean的创建过程。
                    BeanDefinitionBuilder beanDefinitionBuilder = BeanDefinitionBuilder.genericBeanDefinition(MyHttpClientFactoryBean.class);
                    //设置FactoryBean实现类中自定义的属性,这里我们设置@MyHttpClient标识的类,用于生成代理实现类,
//                    将这个被注解后的接口路径添加到进去
                    beanDefinitionBuilder.addPropertyValue("interfaceClass",beanDefinitionMetadata.getClassName());
                    assert beanName != null;
                    //正式定义Bean
                    registry.registerBeanDefinition(beanName,beanDefinitionBuilder.getBeanDefinition());
                }
            }
        }
    }

    private String getClientName(Map<String, Object> clientAnnotationAttributes, AnnotationMetadata beanDefinitionMetadata) {
        if (clientAnnotationAttributes == null){
            throw new RuntimeException("value必须有值");
        }
        Object value = clientAnnotationAttributes.get("value");
        if (value != null && !value.toString().equals("")){
            return value.toString();
        }
        if (value == null || value.toString().isEmpty()) {
            //如果没有自定义名称，默认用接口简单类名，首字母小写
            String className = beanDefinitionMetadata.getClassName();
            String simpleName = ClassUtils.getShortName(className);
            return Introspector.decapitalize(simpleName); // 如 UserServiceClient → userServiceClient
        }
        return value.toString();
    }

    protected ClassPathScanningCandidateComponentProvider getScanner() {

        return new ClassPathScanningCandidateComponentProvider(false, this.environment) {
            @Override
            protected boolean isCandidateComponent(AnnotatedBeanDefinition beanDefinition) {
                boolean isCandidate = false;
//                isIndependent只接受 不是内部类
                if (beanDefinition.getMetadata().isIndependent()) {
//                    isAnnotation 如果该不是注解本身
                    if (!beanDefinition.getMetadata().isAnnotation()) {
                        isCandidate = true;
                    }
                }
                return isCandidate;
            }
        };
    }
}
