package com.rk.bt3.service;

import com.rk.bt3.config.HibernateUtils;
import com.rk.bt3.entity.Product;
import jakarta.persistence.LockModeType;
import org.hibernate.Session;
import org.hibernate.Transaction;

public class ProductService {

    public void buyProduct(Long productId) {

        Session session = HibernateUtils.getSessionFactory().openSession();

        Transaction tx = null;

        try {

            tx = session.beginTransaction();

            Product product = session.find(Product.class, productId, LockModeType.PESSIMISTIC_WRITE);

            if (product == null) {
                throw new Exception("Product not found!");
            }

            if (product.getStock() <= 0) {

                System.out.println(Thread.currentThread().getName() + " : Empty Stock!");

                tx.rollback();
                return;
            }

            Thread.sleep(3000);

            product.setStock(product.getStock() - 1);

            session.update(product);

            tx.commit();

            System.out.println(Thread.currentThread().getName() + " : Purchase Successfully!");

        } catch (Exception e) {

            if (tx != null) {
                tx.rollback();
            }

            System.out.println(Thread.currentThread().getName() + " : " + e.getMessage());

        } finally {

            session.close();
        }
    }
}