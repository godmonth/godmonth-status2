package com.godmonth.status2.annotations;

/**
 * 对象类型标识，由领域模型可选实现。
 * <p>
 * 保存跃迁记录时，模型实现了本接口就用 {@link #getTypeRef()} 作为对象类型，否则用模型类的全名。
 * 如果实体的 JPA 注解标在 getter 上，实现方法需要加 Transient 注解，避免被当成数据库列。
 *
 * @author shenyue
 */
public interface TypeRefProvider {

    String getTypeRef();

}
