# 🍽️ FEFO Inventory Management System for Restaurants

⭐ Built to reduce food waste using **First Expiry First Out (FEFO)** logic

---

## 📌 Problem Statement

Restaurants often face:

* Food wastage due to poor inventory tracking
* Expired stock being used or discarded
* Lack of visibility into real-time inventory

This leads to **financial loss and inefficiency**.

---

## 💡 Solution

This system implements **FEFO (First Expiry First Out)** to ensure:

* Items with earliest expiry are used first
* Real-time tracking of inventory and usage
* Automated alerts for expiring stock

---

## 🚀 Key Features

* 📦 **FEFO Consumption Algorithm**
  Automatically deducts stock based on earliest expiry

* ⚠️ **Expiry Alerts (48-hour window)**
  Identifies batches nearing expiry

* 📊 **Inventory Dashboard**
  View total stock per ingredient

* 📉 **Wastage Analytics**
  Track financial loss due to wastage

* 📥 **Receive Shipment Module**
  Add new inventory batches dynamically

* 🔐 **User Authentication & Multi-Tenancy**
  Each user manages their own restaurant outlet

---

## 🛠️ Tech Stack

* **Backend:** Java, Spring Boot
* **Database:** MySQL
* **ORM:** Spring Data JPA (Hibernate)
* **Frontend:** HTML, CSS, JavaScript
* **Build Tool:** Maven

---

## ⚙️ System Architecture

The project follows a layered architecture:

* **Database Layer** → MySQL schema (items, batches, logs, users)
* **Entity Layer** → Java classes mapped to tables
* **Repository Layer** → Data access using JPA
* **Service Layer** → Core logic (FEFO, analytics)
* **Controller Layer** → REST APIs
* **Frontend** → UI for interaction

---

## 🔄 How FEFO Works

1. Fetch all available batches for an item
2. Sort by **expiry date (ascending)**
3. Deduct quantity starting from earliest expiry batch
4. Log each consumption event

---

## 📂 Project Structure

```
sql/        → Database schema & seed data  
src/        → Java backend code  
target/     → Build files (ignored in production)  
pom.xml     → Maven configuration  
```

---

## 📊 Key Learnings

* Designed a **real-world inventory system**
* Implemented **FEFO algorithm with transactional safety**
* Worked with **Spring Boot + JPA for backend development**
* Built **multi-user system with authentication**
* Developed **data-driven analytics features**

---

## 🚀 Future Improvements

* Add predictive analytics for demand forecasting
* Improve UI/UX with modern frameworks
* Deploy as a cloud-based SaaS product

---

## 🤝 Contributing

Open to improvements and suggestions!

---

<div align="center">
    <p>Made with ❤️</p>
</div>
